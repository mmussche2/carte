package fr.carte.back.controller;
import fr.carte.back.exception.GlobalExceptionHandler;
import fr.carte.back.service.CirconscriptionService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import fr.carte.back.security.AuthController;
import fr.carte.back.security.SecurityConfig;
import fr.carte.back.security.TokenService;

/**
 * Test « tranche » : seule la couche web est chargée (contrôleurs, validation, gestion d'erreurs, sécurité).
 * Le service et la base sont absents ou mockés, donc le test est rapide et ne nécessite pas Docker.
 */
@WebMvcTest({ CirconscriptionController.class, AuthController.class })
@Import({ SecurityConfig.class, GlobalExceptionHandler.class })
class CirconscriptionWebTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	CirconscriptionService service;

	@MockitoBean
	TokenService tokens;

	@Test
	void longitudeHorsBornesEst400AvecLaListeDesErreurs() throws Exception {
		mvc.perform(get("/api/circonscriptions/point").param("lon", "200").param("lat", "48"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.erreurs[0]").value(org.hamcrest.Matchers.containsString("lon")));
		verifyNoInteractions(service);
	}

	@Test
	void rayonNegatifEst400() throws Exception {
		mvc.perform(get("/api/circonscriptions/proches").param("lon", "2").param("lat", "48").param("rayonKm", "-5"))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(service);
	}

	@Test
	void parametreObligatoireManquantEst400() throws Exception {
		mvc.perform(get("/api/circonscriptions/point").param("lon", "2"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void loginAvecChampsVidesEst400AvecLesChampsEnErreur() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"\",\"password\":null}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erreurs.length()").value(2));
		verifyNoInteractions(tokens);
	}

	@Test
	void loginAvecJsonMalformeEst400() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{pas du json"))
				.andExpect(status().isBadRequest());
	}
}
