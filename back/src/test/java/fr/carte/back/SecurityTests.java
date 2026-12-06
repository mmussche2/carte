package fr.carte.back;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(PostgisTestConfig.class)
@AutoConfigureMockMvc
class SecurityTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JwtEncoder encoder;

	@Autowired
	JsonMapper json;

	@Test
	void laLectureResteOuverte() throws Exception {
		mvc.perform(get("/api/deputes")).andExpect(status().isOk());
	}

	@Test
	void loginAvecBonsIdentifiantsDonneUnJwt() throws Exception {
		mvc.perform(loginRequest("admin", "admin-dev-password"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("Bearer"))
				.andExpect(jsonPath("$.token").isNotEmpty());
	}

	@Test
	void loginAvecMauvaisMotDePasseEst401() throws Exception {
		mvc.perform(loginRequest("admin", "faux")).andExpect(status().isUnauthorized());
	}

	@Test
	void loginSansIdentifiantsEst400() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void postSansTokenEst401() throws Exception {
		mvc.perform(post("/api/ecriture")).andExpect(status().isUnauthorized());
	}

	@Test
	void postAvecRoleNonAdminEst403() throws Exception {
		mvc.perform(post("/api/ecriture").header("Authorization", "Bearer " + token("USER", Instant.now().plusSeconds(60))))
				.andExpect(status().isForbidden());
	}

	@Test
	void postAvecTokenExpireEst401() throws Exception {
		mvc.perform(post("/api/ecriture").header("Authorization",
				"Bearer " + token("ADMIN", Instant.now().minusSeconds(3600))))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void postAvecTokenAdminObtenuParLoginEstAutorise() throws Exception {
		MvcResult login = mvc.perform(loginRequest("admin", "admin-dev-password")).andReturn();
		String jwt = json.readTree(login.getResponse().getContentAsString()).get("token").asString();
		// la route n'existe pas : 404 prouve que l'autorisation est passée (ni 401 ni 403)
		mvc.perform(post("/api/ecriture").header("Authorization", "Bearer " + jwt)).andExpect(status().isNotFound());
	}

	@Test
	void actuatorHealthEstPublic() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

	@Test
	void actuatorEnvExigeAdmin() throws Exception {
		mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
		mvc.perform(get("/actuator/env").header("Authorization",
				"Bearer " + token("USER", Instant.now().plusSeconds(60)))).andExpect(status().isForbidden());
	}

	@Test
	void actuatorEnvMasqueLesValeurs() throws Exception {
		String body = mvc.perform(get("/actuator/env").header("Authorization",
				"Bearer " + token("ADMIN", Instant.now().plusSeconds(60))))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		org.assertj.core.api.Assertions.assertThat(body).contains("app.security.jwt-secret")
				.doesNotContain("dev-only-secret").doesNotContain("admin-dev-password");
	}

	private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder loginRequest(String user,
			String password) {
		return post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + user + "\",\"password\":\"" + password + "\"}");
	}

	private String token(String role, Instant expiresAt) {
		Instant issued = expiresAt.minusSeconds(120);
		JwtClaimsSet claims = JwtClaimsSet.builder().subject("test").issuedAt(issued).expiresAt(expiresAt)
				.claim("roles", java.util.List.of(role)).build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}
}
