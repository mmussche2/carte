package fr.carte.back.service;
import fr.carte.back.mapper.CirconscriptionMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Point;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import fr.carte.back.dto.DeputeCirconscriptionDto;
import fr.carte.back.dto.FeatureCollectionDto;
import fr.carte.back.dto.FeatureDto;
import fr.carte.back.dto.ProcheDto;
import fr.carte.back.entity.Circonscription;
import fr.carte.back.entity.CirconscriptionGeometrie;
import fr.carte.back.entity.Controverse;
import fr.carte.back.entity.Depute;
import fr.carte.back.repository.CirconscriptionGeometrieRepository;
import fr.carte.back.repository.CirconscriptionRepository;

@ExtendWith(MockitoExtension.class)
class CirconscriptionServiceTests {

	@Mock
	CirconscriptionRepository circonscriptions;

	@Mock
	CirconscriptionGeometrieRepository geometries;

	@Mock
	CirconscriptionMapper mapper;

	@InjectMocks
	CirconscriptionService service;

	@Test
	void featureCollectionSansGroupeChargeToutesLesCirconscriptionsAvecLeurGeometrie() {
		Circonscription ain = circonscription("0101");
		Circonscription paris = circonscription("7501");
		when(circonscriptions.findAllAvecDepute()).thenReturn(List.of(ain, paris));
		CirconscriptionGeometrie gParis = geometrie("7501", "{\"p\":1}"), gAin = geometrie("0101", "{\"a\":1}");
		when(geometries.findByCodes(List.of("0101", "7501"))).thenReturn(List.of(gParis, gAin));
		FeatureDto fAin = feature(), fParis = feature();
		when(mapper.toFeature(ain, "{\"a\":1}")).thenReturn(fAin);
		when(mapper.toFeature(paris, "{\"p\":1}")).thenReturn(fParis);

		FeatureCollectionDto result = service.featureCollection(Optional.empty());

		assertThat(result.type()).isEqualTo("FeatureCollection");
		assertThat(result.features()).containsExactly(fAin, fParis);
		verify(circonscriptions, never()).findByGroupe(anyString());
	}

	@Test
	void featureCollectionAvecGroupeFiltreSurLeGroupe() {
		Circonscription ain = circonscription("0101");
		when(circonscriptions.findByGroupe("RN")).thenReturn(List.of(ain));
		CirconscriptionGeometrie g = geometrie("0101", "{}");
		when(geometries.findByCodes(List.of("0101"))).thenReturn(List.of(g));
		FeatureDto f = feature();
		when(mapper.toFeature(ain, "{}")).thenReturn(f);

		FeatureCollectionDto result = service.featureCollection(Optional.of("RN"));

		assertThat(result.features()).containsExactly(f);
		verify(circonscriptions, never()).findAllAvecDepute();
	}

	@Test
	void featureCollectionVideSiAucuneCirconscription() {
		when(circonscriptions.findByGroupe("XXX")).thenReturn(List.of());
		when(geometries.findByCodes(List.of())).thenReturn(List.of());

		assertThat(service.featureCollection(Optional.of("XXX")).features()).isEmpty();
	}

	@Test
	void featureParCodeRetourneLaCirconscriptionAvecSaGeometrie() {
		Circonscription ain = circonscription("0104");
		when(circonscriptions.findByCodeIgnoreCase("0104")).thenReturn(Optional.of(ain));
		CirconscriptionGeometrie g = geometrie("0104", "{}");
		when(geometries.findByCodes(List.of("0104"))).thenReturn(List.of(g));
		FeatureDto f = feature();
		when(mapper.toFeature(ain, "{}")).thenReturn(f);

		assertThat(service.feature("0104")).contains(f);
	}

	@Test
	void featureParCodeInconnuEstVide() {
		when(circonscriptions.findByCodeIgnoreCase("XXXX")).thenReturn(Optional.empty());

		assertThat(service.feature("XXXX")).isEmpty();
		verify(geometries, never()).findByCodes(any());
	}

	@Test
	void circonscriptionAtConstruitUnPointWgs84LongitudeLatitude() {
		Circonscription paris = circonscription("7507");
		when(geometries.findCodeContenant(any(Point.class))).thenReturn(Optional.of("7507"));
		when(circonscriptions.findByCodeIgnoreCase("7507")).thenReturn(Optional.of(paris));
		CirconscriptionGeometrie g = geometrie("7507", "{}");
		when(geometries.findByCodes(List.of("7507"))).thenReturn(List.of(g));
		FeatureDto f = feature();
		when(mapper.toFeature(paris, "{}")).thenReturn(f);

		assertThat(service.circonscriptionAt(2.3499, 48.853)).contains(f);

		ArgumentCaptor<Point> point = ArgumentCaptor.forClass(Point.class);
		verify(geometries).findCodeContenant(point.capture());
		assertThat(point.getValue().getX()).isEqualTo(2.3499);
		assertThat(point.getValue().getY()).isEqualTo(48.853);
		assertThat(point.getValue().getSRID()).isEqualTo(4326);
	}

	@Test
	void circonscriptionAtHorsDeToutesLesCirconscriptionsEstVide() {
		when(geometries.findCodeContenant(any(Point.class))).thenReturn(Optional.empty());

		assertThat(service.circonscriptionAt(-30, 40)).isEmpty();
		verify(circonscriptions, never()).findByCodeIgnoreCase(anyString());
	}

	@Test
	void prochesConvertitLeRayonEnMetresEtConserveLOrdreParDistance() {
		Circonscription a = circonscription("7507"), b = circonscription("7508");
		when(circonscriptions.findProches(2.35, 48.85, 5000.0))
				.thenReturn(List.of(proche("7508", 0.0), proche("7507", 1.25)));
		// le repository ne garantit pas l'ordre de findByCodeIn
		when(circonscriptions.findByCodeIn(List.of("7508", "7507"))).thenReturn(List.of(a, b));
		DeputeCirconscriptionDto dA = resume("7507"), dB = resume("7508");
		when(mapper.toDeputeCirconscription(a)).thenReturn(dA);
		when(mapper.toDeputeCirconscription(b)).thenReturn(dB);

		List<ProcheDto> result = service.proches(2.35, 48.85, 5);

		assertThat(result).containsExactly(new ProcheDto(dB, 0.0), new ProcheDto(dA, 1.25));
	}

	@Test
	void deputesIgnoreLesSiegesSansDepute() {
		Circonscription avec = circonscriptionAvecDepute("0101", Set.of());
		Circonscription sans = circonscription("0102");
		when(circonscriptions.findAllAvecDepute()).thenReturn(List.of(avec, sans));
		DeputeCirconscriptionDto d = resume("0101");
		when(mapper.toDeputeCirconscription(avec)).thenReturn(d);

		assertThat(service.deputes(false)).containsExactly(d);
	}

	@Test
	void deputesAvecControversesNeGardeQueCeuxQuiEnOnt() {
		Circonscription avec = circonscriptionAvecDepute("0101", Set.of(mock(Controverse.class)));
		Circonscription sans = circonscriptionAvecDepute("0102", Set.of());
		when(circonscriptions.findAllAvecDepute()).thenReturn(List.of(avec, sans));
		DeputeCirconscriptionDto d = resume("0101");
		when(mapper.toDeputeCirconscription(avec)).thenReturn(d);

		assertThat(service.deputes(true)).containsExactly(d);
		verify(mapper, never()).toDeputeCirconscription(sans);
	}

	private static Circonscription circonscription(String code) {
		Circonscription c = mock(Circonscription.class);
		lenient(c, code);
		return c;
	}

	private static Circonscription circonscriptionAvecDepute(String code, Set<Controverse> controverses) {
		Circonscription c = circonscription(code);
		Depute d = mock(Depute.class);
		org.mockito.Mockito.lenient().when(d.getControverses()).thenReturn(controverses);
		when(c.getDepute()).thenReturn(d);
		return c;
	}

	/** getCode() n'est pas appelé dans tous les scénarios : stub tolérant. */
	private static void lenient(Circonscription c, String code) {
		org.mockito.Mockito.lenient().when(c.getCode()).thenReturn(code);
	}

	private static CirconscriptionGeometrie geometrie(String code, String geoJson) {
		CirconscriptionGeometrie g = mock(CirconscriptionGeometrie.class);
		when(g.getCode()).thenReturn(code);
		when(g.getGeoJson()).thenReturn(geoJson);
		return g;
	}

	private static FeatureDto feature() {
		return new FeatureDto("Feature", null, Map.of());
	}

	private static DeputeCirconscriptionDto resume(String code) {
		return new DeputeCirconscriptionDto(null, code, "circo " + code, "Dept");
	}

	private static CirconscriptionRepository.Proche proche(String code, double distanceKm) {
		return new CirconscriptionRepository.Proche() {
			@Override
			public String getCode() {
				return code;
			}

			@Override
			public double getDistanceKm() {
				return distanceKm;
			}
		};
	}
}
