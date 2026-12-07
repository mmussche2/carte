package fr.carte.back.client;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import com.anthropic.models.messages.WebSearchResultBlock;
import com.anthropic.models.messages.WebSearchTool20260209;

import fr.carte.back.config.CasserolesProperties;
import fr.carte.back.dto.ControverseDto;
import fr.carte.back.dto.ControverseRequest;
import fr.carte.back.exception.RechercheCasserolesException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cherche sur le web, via Claude, les casseroles documentées d'un député : à partir de la liste déjà connue,
 * ne renvoie que des faits nouveaux, chacun avec ses sources.
 */
@Component
@ConditionalOnProperty(name = "app.casseroles.enabled", havingValue = "true")
public class CasserolesClaudeClient {

	static final String SYSTEM_PROMPT = """
			Tu aides à tenir à jour un annuaire sourcé des « casseroles » (controverses documentées) de députés français.
			Recherche sur le web les affaires, mises en examen, condamnations, enquêtes ou polémiques établies
			concernant le député indiqué, y compris récentes.

			Règles strictes :
			- N'utilise que des sources fiables : presse nationale et régionale reconnue, agences, décisions de justice,
			  communiqués officiels. Chaque fait doit avoir au moins une URL que tu as réellement trouvée en recherchant.
			- N'invente rien. Si tu n'es pas certain d'un fait ou d'une date, ne le retiens pas.
			- Respecte la présomption d'innocence : le champ « statut » décrit factuellement l'état de l'affaire
			  (« allégation de presse », « mise en examen », « condamnation en première instance, appel en cours »,
			  « aucune décision judiciaire connue »...). Aucun jugement de valeur.
			- Ne renvoie QUE des faits absents de la liste « déjà connues » fournie. S'il n'y a rien de nouveau,
			  renvoie une liste vide.
			- Homonymes : vérifie qu'il s'agit bien du député concerné.

			Réponds uniquement par un tableau JSON, sans texte autour ni bloc de code. Chaque élément :
			{"date": "AAAA-MM-JJ ou AAAA", "type": "catégorie courte (100 caractères max)", "statut": "...",
			"resume": "2 à 4 phrases factuelles", "sources": ["https://..."]}
			""";

	private final AnthropicClient client;
	private final CasserolesProperties properties;
	private final JsonMapper jsonMapper;

	public CasserolesClaudeClient(AnthropicClient client, CasserolesProperties properties, JsonMapper jsonMapper) {
		this.client = client;
		this.properties = properties;
		this.jsonMapper = jsonMapper;
	}

	/**
	 * @param deputeNom  « Prénom Nom »
	 * @param groupe     sigle du groupe politique (peut être null)
	 * @param existantes casseroles déjà en base (publiées ou en attente)
	 * @return les casseroles nouvelles, dont les sources ont toutes été vues dans les résultats de recherche
	 */
	public List<ControverseRequest> rechercher(String deputeNom, String groupe, List<ControverseDto> existantes) {
		Message reponse;
		try {
			reponse = client.messages().create(MessageCreateParams.builder()
					.model(properties.model())
					.maxTokens(16000L)
					.thinking(ThinkingConfigAdaptive.builder().build())
					.outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.MEDIUM).build())
					.system(SYSTEM_PROMPT)
					.addTool(WebSearchTool20260209.builder().maxUses((long) properties.maxRecherches()).build())
					.addUserMessage(question(deputeNom, groupe, existantes))
					.build());
		} catch (AnthropicException e) {
			throw new RechercheCasserolesException("Appel Claude en échec pour " + deputeNom, e);
		}
		if (reponse.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
			throw new RechercheCasserolesException("Claude a refusé de répondre pour " + deputeNom);
		}
		if (reponse.stopReason().filter(StopReason.MAX_TOKENS::equals).isPresent()) {
			throw new RechercheCasserolesException("Réponse tronquée (max_tokens) pour " + deputeNom);
		}
		return extraire(reponse, deputeNom);
	}

	private String question(String deputeNom, String groupe, List<ControverseDto> existantes) {
		String connues = existantes.isEmpty() ? "[]" : jsonMapper.writeValueAsString(existantes);
		return """
				Date du jour : %s
				Député : %s%s

				Casseroles déjà connues (ne pas les renvoyer) :
				%s
				""".formatted(LocalDate.now(), deputeNom, groupe == null ? "" : " (groupe " + groupe + ")", connues);
	}

	/** Parse le tableau JSON de la réponse et ne garde que les sources réellement issues de la recherche web. */
	List<ControverseRequest> extraire(Message reponse, String deputeNom) {
		Set<String> urlsVues = urlsDesRecherches(reponse);
		String texte = reponse.content().stream()
				.flatMap(b -> b.text().stream())
				.map(t -> t.text())
				.collect(Collectors.joining());
		int debut = texte.indexOf('[');
		int fin = texte.lastIndexOf(']');
		if (debut < 0 || fin < debut) {
			throw new RechercheCasserolesException("Réponse sans tableau JSON pour " + deputeNom);
		}
		ControverseRequest[] trouvees;
		try {
			trouvees = jsonMapper.readValue(texte.substring(debut, fin + 1), ControverseRequest[].class);
		} catch (RuntimeException e) {
			throw new RechercheCasserolesException("JSON illisible pour " + deputeNom, e);
		}
		List<ControverseRequest> retenues = new ArrayList<>();
		for (ControverseRequest c : trouvees) {
			if (c == null || c.sources() == null) {
				continue;
			}
			List<String> sources = c.sources().stream().filter(urlsVues::contains).distinct().toList();
			if (!sources.isEmpty()) {
				retenues.add(new ControverseRequest(c.date(), c.type(), c.statut(), c.resume(), sources));
			}
		}
		return retenues;
	}

	private static Set<String> urlsDesRecherches(Message reponse) {
		Set<String> urls = new LinkedHashSet<>();
		for (ContentBlock bloc : reponse.content()) {
			bloc.webSearchToolResult().ifPresent(resultat -> {
				if (resultat.content().isResultBlocks()) {
					for (WebSearchResultBlock r : resultat.content().asResultBlocks()) {
						urls.add(r.url());
					}
				}
			});
		}
		return urls;
	}
}
