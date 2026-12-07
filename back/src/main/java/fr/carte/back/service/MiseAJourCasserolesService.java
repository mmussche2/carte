package fr.carte.back.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import fr.carte.back.client.CasserolesClaudeClient;
import fr.carte.back.config.CasserolesProperties;
import fr.carte.back.dto.ControverseDto;
import fr.carte.back.dto.ControverseRequest;
import fr.carte.back.entity.Controverse;
import fr.carte.back.entity.Depute;
import fr.carte.back.exception.DeputeIntrouvableException;
import fr.carte.back.mapper.CirconscriptionMapper;
import fr.carte.back.repository.DeputeControverseRepository;
import fr.carte.back.repository.DeputeRepository;
import jakarta.validation.Validator;

/**
 * Mise à jour quotidienne : pour chaque député (le moins récemment vérifié d'abord), demande à Claude les casseroles
 * nouvelles et les enregistre <b>non publiées</b> (à valider par un admin).
 * Les appels à Claude se font hors transaction ; une erreur sur un député n'arrête pas les suivants.
 */
@Service
@ConditionalOnProperty(name = "app.casseroles.enabled", havingValue = "true")
public class MiseAJourCasserolesService {

	private static final Logger log = LoggerFactory.getLogger(MiseAJourCasserolesService.class);

	/** Ce qu'il faut savoir d'un député pour interroger Claude. */
	private record Contexte(String nom, String groupe, List<ControverseDto> existantes) {
	}

	private final DeputeRepository deputes;
	private final DeputeControverseRepository controverses;
	private final CasserolesClaudeClient claude;
	private final CirconscriptionMapper mapper;
	private final Validator validator;
	private final CasserolesProperties properties;
	private final TransactionTemplate transaction;

	public MiseAJourCasserolesService(DeputeRepository deputes, DeputeControverseRepository controverses,
			CasserolesClaudeClient claude, CirconscriptionMapper mapper, Validator validator,
			CasserolesProperties properties, PlatformTransactionManager transactionManager) {
		this.deputes = deputes;
		this.controverses = controverses;
		this.claude = claude;
		this.mapper = mapper;
		this.validator = validator;
		this.properties = properties;
		this.transaction = new TransactionTemplate(transactionManager);
	}

	@Scheduled(cron = "${app.casseroles.cron}")
	public void mettreAJourTous() {
		List<String> ids = deputes.idsParAncienneteDeVerification(properties.limiteDeputes());
		log.info("Mise à jour des casseroles : {} député(s) à vérifier", ids.size());
		int ajoutees = 0;
		int echecs = 0;
		for (String id : ids) {
			try {
				ajoutees += mettreAJour(id);
			} catch (RuntimeException e) {
				echecs++;
				log.warn("Mise à jour des casseroles en échec pour {} : {}", id, e.getMessage());
			}
		}
		log.info("Mise à jour des casseroles terminée : {} ajoutée(s) à valider, {} échec(s)", ajoutees, echecs);
	}

	/** Traite un député ; retourne le nombre de casseroles ajoutées (non publiées). */
	int mettreAJour(String deputeId) {
		Contexte contexte = transaction.execute(s -> lireContexte(deputeId));
		List<ControverseRequest> trouvees = claude.rechercher(contexte.nom(), contexte.groupe(),
				contexte.existantes());
		Integer ajoutees = transaction.execute(s -> enregistrer(deputeId, trouvees));
		return ajoutees == null ? 0 : ajoutees;
	}

	private Contexte lireContexte(String deputeId) {
		Depute depute = deputes.findById(deputeId).orElseThrow(() -> new DeputeIntrouvableException(deputeId));
		return new Contexte(depute.getPrenom() + " " + depute.getNom(),
				depute.getGroupe() == null ? null : depute.getGroupe().getSigle(), existantes(deputeId));
	}

	/** Casseroles déjà en base, y compris celles en attente de validation. */
	private List<ControverseDto> existantes(String deputeId) {
		return controverses.findByDeputeId(deputeId).stream().map(mapper::toDto).toList();
	}

	private int enregistrer(String deputeId, List<ControverseRequest> trouvees) {
		Depute depute = deputes.findById(deputeId).orElseThrow(() -> new DeputeIntrouvableException(deputeId));
		List<ControverseDto> connues = new ArrayList<>(existantes(deputeId));
		int ajoutees = 0;
		for (ControverseRequest c : trouvees) {
			if (!validator.validate(c).isEmpty()) {
				log.warn("Casserole ignorée pour {} (invalide) : {}", deputeId, c);
				continue;
			}
			if (!estNouvelle(c, connues)) {
				continue;
			}
			Controverse controverse = new Controverse(depute, c.date(), c.type().strip(), c.statut().strip(),
					c.resume().strip(), new LinkedHashSet<>(c.sources()), false, Controverse.ORIGINE_AUTO);
			connues.add(mapper.toDto(controverses.save(controverse)));
			ajoutees++;
		}
		deputes.marquerVerifie(deputeId);
		return ajoutees;
	}

	/** Doublon : même date et même type, ou au moins une source déjà utilisée pour ce député. */
	static boolean estNouvelle(ControverseRequest c, List<ControverseDto> connues) {
		String type = c.type().strip().toLowerCase(Locale.ROOT);
		for (ControverseDto k : connues) {
			boolean memeFait = k.date().equals(c.date()) && k.type().strip().toLowerCase(Locale.ROOT).equals(type);
			boolean memeSource = k.sources().stream().anyMatch(c.sources()::contains);
			if (memeFait || memeSource) {
				return false;
			}
		}
		return true;
	}
}
