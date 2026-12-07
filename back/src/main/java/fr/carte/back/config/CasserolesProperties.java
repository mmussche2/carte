package fr.carte.back.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Mise à jour quotidienne des casseroles par Claude ({@code app.casseroles.*}).
 *
 * @param enabled                 active le job (et le client Anthropic, qui lit {@code ANTHROPIC_API_KEY})
 * @param cron                    planification (cron Spring à 6 champs)
 * @param model                   modèle Claude utilisé pour la recherche
 * @param maxDeputesParExecution  plafond de députés traités par exécution (0 = tous)
 * @param maxRecherches           nombre maximal de recherches web par député
 */
@ConfigurationProperties("app.casseroles")
public record CasserolesProperties(boolean enabled, String cron, String model, int maxDeputesParExecution,
		int maxRecherches) {

	public CasserolesProperties {
		if (maxDeputesParExecution < 0 || maxRecherches < 1) {
			throw new IllegalArgumentException(
					"app.casseroles : max-deputes-par-execution >= 0 et max-recherches >= 1 attendus");
		}
	}

	/** Nombre de députés à traiter, sous forme de limite SQL. */
	public int limiteDeputes() {
		return maxDeputesParExecution == 0 ? Integer.MAX_VALUE : maxDeputesParExecution;
	}
}
