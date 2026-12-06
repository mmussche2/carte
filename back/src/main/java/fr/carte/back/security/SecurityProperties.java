package fr.carte.back.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security")
public record SecurityProperties(String adminUsername, String adminPassword, String jwtSecret, Duration jwtTtl) {

	public SecurityProperties {
		if (jwtSecret == null || jwtSecret.getBytes().length < 32) {
			throw new IllegalArgumentException("app.security.jwt-secret doit faire au moins 32 octets (HS256)");
		}
	}
}
