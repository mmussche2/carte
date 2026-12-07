package fr.carte.back.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import fr.carte.back.PostgisTestConfig;
import tools.jackson.databind.json.JsonMapper;

/** Proposition anonyme : acceptée sans compte, invisible du public jusqu'à validation par un admin. */
@SpringBootTest
@Import(PostgisTestConfig.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.propositions.max-par-heure=3")
class PropositionControllerTests {

	private static final String DEPUTE_ID = "PA1008";
	private static final String TYPE = "zz-proposition-utilisateur";

	private static final String VALIDE = """
			{"date":"2026-03-15","type":"%s","statut":"allégation de presse",
			 "resume":"Résumé de test.","sources":["https://exemple.fr/a"]}""".formatted(TYPE);

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@AfterEach
	void nettoyer() {
		jdbc.update("DELETE FROM controverse WHERE type = ?", TYPE);
	}

	private static MockHttpServletRequestBuilder proposition(String deputeId, String corps, String ip) {
		return post("/api/deputes/" + deputeId + "/controverses/propositions")
				.contentType(MediaType.APPLICATION_JSON).header("X-Forwarded-For", ip).content(corps);
	}

	@Test
	void unAnonymePeutProposerEtElleResteInvisible() throws Exception {
		mvc.perform(proposition(DEPUTE_ID, VALIDE, "10.0.0.1")).andExpect(status().isAccepted());

		String origine = jdbc.queryForObject(
				"SELECT origine || '/' || publiee FROM controverse WHERE type = ?", String.class, TYPE);
		org.assertj.core.api.Assertions.assertThat(origine).isEqualTo("utilisateur/false");
		mvc.perform(get("/api/deputes").param("avecControverses", "true"))
				.andExpect(jsonPath("$[*].depute.controverses[*].type", not(hasItem(TYPE))));
	}

	@Test
	void propositionInvalideEst400() throws Exception {
		mvc.perform(proposition(DEPUTE_ID, VALIDE.replace("https://exemple.fr/a", "pas-une-url"), "10.0.0.2"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void deputeInconnuEst404() throws Exception {
		mvc.perform(proposition("PA0", VALIDE, "10.0.0.3")).andExpect(status().isNotFound());
	}

	@Test
	void auDelaDuQuotaParIpEst429() throws Exception {
		for (int i = 0; i < 3; i++) {
			mvc.perform(proposition(DEPUTE_ID, VALIDE, "10.0.0.4")).andExpect(status().isAccepted());
		}
		mvc.perform(proposition(DEPUTE_ID, VALIDE, "10.0.0.4")).andExpect(status().isTooManyRequests());
		mvc.perform(proposition(DEPUTE_ID, VALIDE, "10.0.0.5")).andExpect(status().isAccepted());
	}

	@Test
	void laCreationDirecteResteReserveALAdmin() throws Exception {
		mvc.perform(post("/api/deputes/" + DEPUTE_ID + "/controverses")
				.contentType(MediaType.APPLICATION_JSON).content(VALIDE)).andExpect(status().isUnauthorized());
	}
}
