package fr.carte.back.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.anthropic.core.ObjectMappers;
import com.anthropic.models.messages.Message;

import fr.carte.back.dto.ControverseRequest;
import fr.carte.back.exception.RechercheCasserolesException;
import tools.jackson.databind.json.JsonMapper;

/** Exploitation de la réponse de Claude (sans appel réseau). */
class CasserolesClaudeClientTests {

	private final CasserolesClaudeClient client = new CasserolesClaudeClient(null, null, JsonMapper.builder().build());

	private static Message reponse(String texte) throws Exception {
		String json = """
				{"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-5","stop_reason":"end_turn",
				 "stop_sequence":null,
				 "usage":{"input_tokens":1,"output_tokens":1},
				 "content":[
				  {"type":"web_search_tool_result","tool_use_id":"srvtoolu_1","content":[
				    {"type":"web_search_result","url":"https://vue.fr/a","title":"A","encrypted_content":"x","page_age":null}]},
				  {"type":"text","text":%s}]}
				""".formatted(ObjectMappers.jsonMapper().writeValueAsString(texte));
		return ObjectMappers.jsonMapper().readValue(json, Message.class);
	}

	@Test
	void neGardeQueLesSourcesVuesDansLesRecherches() throws Exception {
		Message m = reponse("""
				Voici : [{"date":"2026-05-01","type":"t","statut":"s","resume":"r",
				 "sources":["https://vue.fr/a","https://inventee.fr/z"]}]""");

		List<ControverseRequest> r = client.extraire(m, "Jean Dupont");

		assertThat(r).hasSize(1);
		assertThat(r.get(0).sources()).containsExactly("https://vue.fr/a");
	}

	@Test
	void ecarteUneCasseroleDontAucuneSourceNaEteVue() throws Exception {
		Message m = reponse("""
				[{"date":"2026-05-01","type":"t","statut":"s","resume":"r","sources":["https://inventee.fr/z"]}]""");

		assertThat(client.extraire(m, "Jean Dupont")).isEmpty();
	}

	@Test
	void listeVideAccepteeEtReponseSansJsonRefusee() throws Exception {
		assertThat(client.extraire(reponse("[]"), "Jean Dupont")).isEmpty();
		assertThatThrownBy(() -> client.extraire(reponse("Rien à signaler."), "Jean Dupont"))
				.isInstanceOf(RechercheCasserolesException.class);
	}
}
