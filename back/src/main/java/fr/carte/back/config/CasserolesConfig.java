package fr.carte.back.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;

/**
 * Tout ce qui sert à la mise à jour quotidienne n'existe que si {@code app.casseroles.enabled=true} :
 * sans cela, aucune clé API n'est requise et aucun appel n'est fait (tests, CI, développement).
 */
@Configuration
@ConditionalOnProperty(name = "app.casseroles.enabled", havingValue = "true")
@EnableScheduling
@EnableConfigurationProperties(CasserolesProperties.class)
public class CasserolesConfig {

	/** Lit {@code ANTHROPIC_API_KEY} dans l'environnement. */
	@Bean
	AnthropicClient anthropicClient() {
		return AnthropicOkHttpClient.fromEnv();
	}
}
