package fr.carte.back.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;

import fr.carte.back.client.CasserolesClaudeClient;
import fr.carte.back.config.CasserolesProperties;
import fr.carte.back.dto.ControverseRequest;
import fr.carte.back.entity.Controverse;
import fr.carte.back.entity.Depute;
import fr.carte.back.exception.RechercheCasserolesException;
import fr.carte.back.mapper.CirconscriptionMapper;
import fr.carte.back.repository.DeputeControverseRepository;
import fr.carte.back.repository.DeputeRepository;
import jakarta.validation.Validation;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MiseAJourCasserolesServiceTests {

	@Mock
	DeputeRepository deputes;
	@Mock
	DeputeControverseRepository controverses;
	@Mock
	CasserolesClaudeClient claude;
	@Mock
	PlatformTransactionManager transactionManager;
	@Mock
	Depute depute;

	MiseAJourCasserolesService service;

	@BeforeEach
	void init() {
		when(depute.getPrenom()).thenReturn("Jean");
		when(depute.getNom()).thenReturn("Dupont");
		when(deputes.findById("PA1")).thenReturn(Optional.of(depute));
		when(controverses.findByDeputeId("PA1")).thenReturn(List.of());
		when(controverses.save(any(Controverse.class))).thenAnswer(i -> i.getArgument(0));
		service = new MiseAJourCasserolesService(deputes, controverses, claude,
				new CirconscriptionMapper(JsonMapper.builder().build()),
				Validation.buildDefaultValidatorFactory().getValidator(),
				new CasserolesProperties(true, "0 0 3 * * *", "claude-opus-5-5", 0, 5), transactionManager);
	}

	private static ControverseRequest casserole(String date, String type, String... sources) {
		return new ControverseRequest(date, type, "allégation de presse", "Résumé.", List.of(sources));
	}

	@Test
	void ajouteUneNouvelleCasseroleNonPubliee() {
		when(claude.rechercher(eq("Jean Dupont"), any(), anyList()))
				.thenReturn(List.of(casserole("2026-05-01", "emploi fictif", "https://exemple.fr/a")));

		assertThat(service.mettreAJour("PA1")).isEqualTo(1);

		ArgumentCaptor<Controverse> sauvee = ArgumentCaptor.forClass(Controverse.class);
		verify(controverses).save(sauvee.capture());
		assertThat(sauvee.getValue().isPubliee()).isFalse();
		assertThat(sauvee.getValue().getOrigine()).isEqualTo(Controverse.ORIGINE_AUTO);
		assertThat(sauvee.getValue().getSources()).containsExactly("https://exemple.fr/a");
		verify(deputes).marquerVerifie("PA1");
	}

	@Test
	void ignoreUneCasseroleDejaConnueParSaSource() {
		Controverse existante = new Controverse(depute, "2025-01-01", "autre type", "statut", "résumé",
				Set.of("https://exemple.fr/a"));
		when(controverses.findByDeputeId("PA1")).thenReturn(List.of(existante));
		when(claude.rechercher(anyString(), any(), anyList()))
				.thenReturn(List.of(casserole("2026-05-01", "emploi fictif", "https://exemple.fr/a")));

		assertThat(service.mettreAJour("PA1")).isZero();
		verify(controverses, never()).save(any());
		verify(deputes).marquerVerifie("PA1");
	}

	@Test
	void ignoreUneCasseroleDejaConnueParDateEtType() {
		Controverse existante = new Controverse(depute, "2026-05-01", "Emploi fictif", "statut", "résumé",
				Set.of("https://exemple.fr/autre"));
		when(controverses.findByDeputeId("PA1")).thenReturn(List.of(existante));
		when(claude.rechercher(anyString(), any(), anyList()))
				.thenReturn(List.of(casserole("2026-05-01", "emploi fictif", "https://exemple.fr/a")));

		assertThat(service.mettreAJour("PA1")).isZero();
	}

	@Test
	void neGardeQuUneFoisUnMemeFaitRenvoyeDeuxFois() {
		when(claude.rechercher(anyString(), any(), anyList())).thenReturn(List.of(
				casserole("2026-05-01", "emploi fictif", "https://exemple.fr/a"),
				casserole("2026-05-01", "emploi fictif", "https://exemple.fr/b")));

		assertThat(service.mettreAJour("PA1")).isEqualTo(1);
	}

	@Test
	void ignoreUneCasseroleInvalide() {
		when(claude.rechercher(anyString(), any(), anyList())).thenReturn(List.of(
				casserole("15/05/2026", "date mal formée", "https://exemple.fr/a"),
				casserole("2026-05-01", "url invalide", "pas-une-url")));

		assertThat(service.mettreAJour("PA1")).isZero();
		verify(controverses, never()).save(any());
	}

	@Test
	void unEchecSurUnDeputeNArretePasLesSuivants() {
		Depute autre = org.mockito.Mockito.mock(Depute.class);
		when(autre.getPrenom()).thenReturn("Anne");
		when(autre.getNom()).thenReturn("Martin");
		when(deputes.findById("PA2")).thenReturn(Optional.of(autre));
		when(controverses.findByDeputeId("PA2")).thenReturn(List.of());
		when(deputes.idsParAncienneteDeVerification(Integer.MAX_VALUE)).thenReturn(List.of("PA1", "PA2"));
		when(claude.rechercher(eq("Jean Dupont"), any(), anyList()))
				.thenThrow(new RechercheCasserolesException("refus"));
		when(claude.rechercher(eq("Anne Martin"), any(), anyList()))
				.thenReturn(List.of(casserole("2026-05-01", "emploi fictif", "https://exemple.fr/a")));

		service.mettreAJourTous();

		verify(deputes, never()).marquerVerifie("PA1");
		verify(deputes).marquerVerifie("PA2");
		verify(controverses).save(any(Controverse.class));
	}
}
