package fr.carte.back.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import fr.carte.back.PostgisTestConfig;
import tools.jackson.databind.json.JsonMapper;

/** Une controverse proposée automatiquement est invisible du public jusqu'à sa validation par un admin. */
@SpringBootTest
@Import(PostgisTestConfig.class)
@AutoConfigureMockMvc
class AdminControverseControllerTests {

	private static final String TYPE = "zz-proposition-auto";

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	String jwt;
	long id;

	@BeforeEach
	void preparer() throws Exception {
		String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"admin\",\"password\":\"admin-dev-password\"}"))
				.andReturn().getResponse().getContentAsString();
		jwt = json.readTree(body).get("token").asString();
		id = jdbc.queryForObject("""
				INSERT INTO controverse (depute_id, date_evenement, type, statut, resume, publiee, origine)
				VALUES ('PA1008', '2026-06-01', ?, 'allégation de presse', 'Résumé.', FALSE, 'auto') RETURNING id
				""", Long.class, TYPE);
		jdbc.update("INSERT INTO controverse_source (controverse_id, url) VALUES (?, 'https://exemple.fr/auto')", id);
	}

	@AfterEach
	void nettoyer() {
		jdbc.update("DELETE FROM controverse WHERE type = ?", TYPE);
	}

	@Test
	void nonPublieeInvisibleDuPublic() throws Exception {
		mvc.perform(get("/api/deputes").param("avecControverses", "true"))
				.andExpect(jsonPath("$[*].depute.controverses[*].type", not(hasItem(TYPE))));
	}

	@Test
	void routesAdminRefuseesSansTokenAdmin() throws Exception {
		mvc.perform(get("/api/admin/controverses")).andExpect(status().isUnauthorized());
		mvc.perform(patch("/api/admin/controverses/" + id)).andExpect(status().isUnauthorized());
		mvc.perform(delete("/api/admin/controverses/" + id)).andExpect(status().isUnauthorized());
	}

	@Test
	void listeLesControversesEnAttente() throws Exception {
		mvc.perform(get("/api/admin/controverses").header("Authorization", "Bearer " + jwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + id + ")].origine").value("auto"))
				.andExpect(jsonPath("$[?(@.id == " + id + ")].sources[0]").value("https://exemple.fr/auto"));
	}

	@Test
	void validationRendLaControverseVisible() throws Exception {
		mvc.perform(patch("/api/admin/controverses/" + id).header("Authorization", "Bearer " + jwt))
				.andExpect(status().isNoContent());

		mvc.perform(get("/api/deputes").param("avecControverses", "true"))
				.andExpect(jsonPath("$[*].depute.controverses[*].type", hasItem(TYPE)));
		mvc.perform(get("/api/admin/controverses").header("Authorization", "Bearer " + jwt))
				.andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());
	}

	@Test
	void rejetSupprimeLaControverse() throws Exception {
		mvc.perform(delete("/api/admin/controverses/" + id).header("Authorization", "Bearer " + jwt))
				.andExpect(status().isNoContent());
		mvc.perform(delete("/api/admin/controverses/" + id).header("Authorization", "Bearer " + jwt))
				.andExpect(status().isNotFound());
	}

	@Test
	void controverseInconnueEst404() throws Exception {
		mvc.perform(patch("/api/admin/controverses/999999999").header("Authorization", "Bearer " + jwt))
				.andExpect(status().isNotFound());
	}
}
