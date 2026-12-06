package fr.carte.back.service;
import fr.carte.back.mapper.CirconscriptionMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.carte.back.dto.DeputeCirconscriptionDto;
import fr.carte.back.dto.FeatureCollectionDto;
import fr.carte.back.dto.FeatureDto;
import fr.carte.back.dto.ProcheDto;
import fr.carte.back.entity.Circonscription;
import fr.carte.back.entity.CirconscriptionGeometrie;
import fr.carte.back.repository.CirconscriptionGeometrieRepository;
import fr.carte.back.repository.CirconscriptionRepository;

/** Fait le lien entre le contrôleur et les repositories : assemble entités, géométries et DTO. */
@Service
@Transactional(readOnly = true)
public class CirconscriptionService {

	private static final GeometryFactory WGS84 = new GeometryFactory(new PrecisionModel(), 4326);

	private final CirconscriptionRepository circonscriptions;
	private final CirconscriptionGeometrieRepository geometries;
	private final CirconscriptionMapper mapper;

	public CirconscriptionService(CirconscriptionRepository circonscriptions,
			CirconscriptionGeometrieRepository geometries, CirconscriptionMapper mapper) {
		this.circonscriptions = circonscriptions;
		this.geometries = geometries;
		this.mapper = mapper;
	}

	/** FeatureCollection, éventuellement filtrée sur le sigle du groupe politique du député. */
	public FeatureCollectionDto featureCollection(Optional<String> groupe) {
		List<Circonscription> liste = groupe.map(circonscriptions::findByGroupe)
				.orElseGet(circonscriptions::findAllAvecDepute);
		return FeatureCollectionDto.of(toFeatures(liste));
	}

	public Optional<FeatureDto> feature(String code) {
		return circonscriptions.findByCodeIgnoreCase(code).map(this::toFeature);
	}

	/** Circonscription contenant le point (longitude, latitude en WGS84), s'il y en a une. */
	public Optional<FeatureDto> circonscriptionAt(double lon, double lat) {
		Point point = WGS84.createPoint(new Coordinate(lon, lat));
		return geometries.findCodeContenant(point)
				.flatMap(circonscriptions::findByCodeIgnoreCase)
				.map(this::toFeature);
	}

	/** Circonscriptions à moins de {@code rayonKm} du point, de la plus proche à la plus éloignée. */
	public List<ProcheDto> proches(double lon, double lat, double rayonKm) {
		List<CirconscriptionRepository.Proche> proches = circonscriptions.findProches(lon, lat, rayonKm * 1000.0);
		Map<String, Circonscription> parCode = circonscriptions
				.findByCodeIn(proches.stream().map(CirconscriptionRepository.Proche::getCode).toList()).stream()
				.collect(Collectors.toMap(Circonscription::getCode, Function.identity()));
		return proches.stream()
				.map(p -> new ProcheDto(mapper.toDeputeCirconscription(parCode.get(p.getCode())), p.getDistanceKm()))
				.toList();
	}

	/** Page de circonscriptions (triées par code) d'un département, avec leur député. */
	public Page<DeputeCirconscriptionDto> parDepartement(String codeDepartement, Pageable pageable) {
		Pageable parCode = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("code"));
		Page<String> codes = circonscriptions.findCodesByDepartement(codeDepartement, parCode);
		Map<String, Circonscription> parCodeMap = circonscriptions.findByCodeIn(codes.getContent()).stream()
				.collect(Collectors.toMap(Circonscription::getCode, Function.identity()));
		return codes.map(code -> mapper.toDeputeCirconscription(parCodeMap.get(code)));
	}

	/** Députés avec leur circonscription ; optionnellement seulement ceux ayant des controverses. */
	public List<DeputeCirconscriptionDto> deputes(boolean avecControverses) {
		return circonscriptions.findAllAvecDepute().stream()
				.filter(c -> c.getDepute() != null)
				.filter(c -> !avecControverses || !c.getDepute().getControverses().isEmpty())
				.map(mapper::toDeputeCirconscription)
				.toList();
	}

	private FeatureDto toFeature(Circonscription c) {
		return toFeatures(List.of(c)).getFirst();
	}

	/** Associe à chaque circonscription sa géométrie GeoJSON (chargée à part). */
	private List<FeatureDto> toFeatures(List<Circonscription> liste) {
		Map<String, String> geoJson = geometries.findByCodes(liste.stream().map(Circonscription::getCode).toList())
				.stream()
				.collect(Collectors.toMap(CirconscriptionGeometrie::getCode, CirconscriptionGeometrie::getGeoJson));
		return liste.stream().map(c -> mapper.toFeature(c, geoJson.get(c.getCode()))).toList();
	}
}
