package fr.carte.back.controller;
import fr.carte.back.PostgisTestConfig;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@Import(PostgisTestConfig.class)
@AutoConfigureMockMvc
class CirconscriptionControllerTests {

	@Autowired
	MockMvc mvc;

	@Test
	void listeToutesLesCirconscriptions() throws Exception {
		mvc.perform(get("/api/circonscriptions"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("FeatureCollection"))
				.andExpect(jsonPath("$.features.length()").value(559));
	}

	@Test
	void circonscriptionParCode() throws Exception {
		mvc.perform(get("/api/circonscriptions/0104"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.properties.nomDepartement").value("Ain"))
				.andExpect(jsonPath("$.type").value("Feature"))
				.andExpect(jsonPath("$.geometry.type").value("Polygon"));
		mvc.perform(get("/api/circonscriptions/XXXX")).andExpect(status().isNotFound());
	}

	@Test
	void deputesAvecControverses() throws Exception {
		mvc.perform(get("/api/deputes").param("avecControverses", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(8)))
				.andExpect(jsonPath("$[0].depute.controverses[0].sources[0]").exists());
	}

	@Test
	void circonscriptionsDUnDepartementPaginees() throws Exception {
		mvc.perform(get("/api/departements/01/circonscriptions").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].codeCirconscription").value("0101"))
				.andExpect(jsonPath("$.page.size").value(2))
				.andExpect(jsonPath("$.page.number").value(0))
				.andExpect(jsonPath("$.page.totalElements").value(5))
				.andExpect(jsonPath("$.page.totalPages").value(3));
	}

	@Test
	void circonscriptionContenantUnPoint() throws Exception {
		// Notre-Dame de Paris
		mvc.perform(get("/api/circonscriptions/point").param("lon", "2.3499").param("lat", "48.8530"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.properties.nomDepartement").value("Paris"));
		// en plein océan Atlantique
		mvc.perform(get("/api/circonscriptions/point").param("lon", "-30").param("lat", "40"))
				.andExpect(status().isNotFound());
	}

	@Test
	void circonscriptionsProchesTrieesParDistance() throws Exception {
		mvc.perform(get("/api/circonscriptions/proches").param("lon", "2.3499").param("lat", "48.8530")
				.param("rayonKm", "5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].distanceKm").value(0.0))
				.andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(1)));
	}
}
