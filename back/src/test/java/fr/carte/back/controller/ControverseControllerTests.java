package fr.carte.back.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import fr.carte.back.PostgisTestConfig;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(PostgisTestConfig.class)
@AutoConfigureMockMvc
class ControverseControllerTests {

	/** Député sans controverse dans les données de départ (Ain, 1re circonscription). */
	private static final String DEPUTE_ID = "PA1008";

	private static final String VALIDE = """
			{"date":"2026-03-15","type":"test","statut":"allégation de presse",
			 "resume":"Résumé de test.","sources":["https://exemple.fr/a","https://exemple.fr/b"]}""";

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	String jwt;

	@BeforeEach
	void connexion() throws Exception {
		String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"admin\",\"password\":\"admin-dev-password\"}"))
				.andReturn().getResponse().getContentAsString();
		jwt = json.readTree(body).get("token").asString();
	}

	@Test
	void creationSansTokenEst401() throws Exception {
		mvc.perform(requete(DEPUTE_ID, VALIDE, false)).andExpect(status().isUnauthorized());
	}

	@Test
	void creationAjouteLaControverseAuDepute() throws Exception {
		String id = premierDeputeSansControverse();
		mvc.perform(requete(id, VALIDE, true))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.date").value("2026-03-15"))
				.andExpect(jsonPath("$.sources.length()").value(2));
		mvc.perform(get("/api/deputes").param("avecControverses", "true"))
				.andExpect(jsonPath("$[?(@.depute.id == '" + id + "')].depute.controverses[0].type").value("test"));
	}

	@Test
	void deputeInconnuEst404() throws Exception {
		mvc.perform(requete("PA0", VALIDE, true)).andExpect(status().isNotFound());
	}

	@Test
	void sansSourceEst400() throws Exception {
		mvc.perform(requete(DEPUTE_ID, VALIDE.replaceAll("\"sources\":\\[.*\\]", "\"sources\":[]"), true))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erreurs[0]").value(org.hamcrest.Matchers.containsString("sources")));
	}

	@Test
	void dateInvalideEtUrlInvalideSont400() throws Exception {
		String corps = VALIDE.replace("2026-03-15", "15/03/2026").replace("https://exemple.fr/a", "pas-une-url");
		mvc.perform(requete(DEPUTE_ID, corps, true))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erreurs.length()").value(2));
	}

	private MockHttpServletRequestBuilder requete(String deputeId, String corps, boolean authentifie) {
		MockHttpServletRequestBuilder r = post("/api/deputes/" + deputeId + "/controverses")
				.contentType(MediaType.APPLICATION_JSON).content(corps);
		return authentifie ? r.header("Authorization", "Bearer " + jwt) : r;
	}

	private String premierDeputeSansControverse() throws Exception {
		String body = mvc.perform(get("/api/deputes")).andReturn().getResponse().getContentAsString();
		for (var d : json.readTree(body)) {
			if (d.get("depute").get("controverses").isEmpty()) {
				return d.get("depute").get("id").asString();
			}
		}
		throw new IllegalStateException("aucun député sans controverse");
	}
}
