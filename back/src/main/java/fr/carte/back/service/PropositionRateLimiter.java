package fr.carte.back.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import fr.carte.back.exception.TropDePropositionsException;

/**
 * Limite le nombre de propositions anonymes par adresse IP sur une fenêtre glissante d'une heure
 * (en mémoire : suffisant pour une instance, repart à zéro au redémarrage).
 */
@Component
public class PropositionRateLimiter {

	private static final Duration FENETRE = Duration.ofHours(1);

	private final int maxParHeure;
	private final Map<String, Deque<Instant>> parIp = new ConcurrentHashMap<>();

	public PropositionRateLimiter(@Value("${app.propositions.max-par-heure:5}") int maxParHeure) {
		this.maxParHeure = maxParHeure;
	}

	/** Enregistre une tentative ; lève {@link TropDePropositionsException} si l'IP a atteint son quota. */
	public void verifier(String ip) {
		verifier(ip, Instant.now());
	}

	void verifier(String ip, Instant maintenant) {
		Instant limite = maintenant.minus(FENETRE);
		parIp.values().removeIf(d -> {
			synchronized (d) {
				d.removeIf(t -> t.isBefore(limite));
				return d.isEmpty();
			}
		});
		Deque<Instant> tentatives = parIp.computeIfAbsent(ip, k -> new ArrayDeque<>());
		synchronized (tentatives) {
			tentatives.removeIf(t -> t.isBefore(limite));
			if (tentatives.size() >= maxParHeure) {
				throw new TropDePropositionsException();
			}
			tentatives.add(maintenant);
		}
	}
}
