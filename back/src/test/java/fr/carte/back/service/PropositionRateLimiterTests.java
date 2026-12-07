package fr.carte.back.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import fr.carte.back.exception.TropDePropositionsException;

class PropositionRateLimiterTests {

	private final PropositionRateLimiter limiteur = new PropositionRateLimiter(2);
	private final Instant t0 = Instant.parse("2026-12-07T10:00:00Z");

	@Test
	void refuseAuDelaDuQuotaPourUneMemeIp() {
		limiteur.verifier("1.1.1.1", t0);
		limiteur.verifier("1.1.1.1", t0.plusSeconds(1));

		assertThatThrownBy(() -> limiteur.verifier("1.1.1.1", t0.plusSeconds(2)))
				.isInstanceOf(TropDePropositionsException.class);
	}

	@Test
	void lesAutresIpNeSontPasAffectees() {
		limiteur.verifier("1.1.1.1", t0);
		limiteur.verifier("1.1.1.1", t0);

		assertThatCode(() -> limiteur.verifier("2.2.2.2", t0)).doesNotThrowAnyException();
	}

	@Test
	void leQuotaSeLibereApresUneHeure() {
		limiteur.verifier("1.1.1.1", t0);
		limiteur.verifier("1.1.1.1", t0);

		assertThatCode(() -> limiteur.verifier("1.1.1.1", t0.plus(Duration.ofMinutes(61)))).doesNotThrowAnyException();
	}
}
