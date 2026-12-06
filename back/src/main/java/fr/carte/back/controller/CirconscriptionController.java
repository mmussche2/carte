package fr.carte.back.controller;
import fr.carte.back.service.CirconscriptionService;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.carte.back.dto.DeputeCirconscriptionDto;
import fr.carte.back.dto.FeatureCollectionDto;
import fr.carte.back.dto.FeatureDto;
import fr.carte.back.dto.ProcheDto;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api")
public class CirconscriptionController {

	private final CirconscriptionService service;

	public CirconscriptionController(CirconscriptionService service) {
		this.service = service;
	}

	@GetMapping(value = "/circonscriptions", produces = "application/geo+json")
	public FeatureCollectionDto circonscriptions(@RequestParam Optional<String> groupe) {
		return service.featureCollection(groupe);
	}

	/** Circonscription contenant le point (longitude, latitude en WGS84). */
	@GetMapping(value = "/circonscriptions/point", produces = "application/geo+json")
	public ResponseEntity<FeatureDto> circonscriptionAt(@RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
			@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat) {
		return ResponseEntity.of(service.circonscriptionAt(lon, lat));
	}

	/** Circonscriptions à moins de {@code rayonKm} du point, de la plus proche à la plus éloignée. */
	@GetMapping("/circonscriptions/proches")
	public List<ProcheDto> proches(@RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
			@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
			@RequestParam(defaultValue = "50") @Positive double rayonKm) {
		return service.proches(lon, lat, rayonKm);
	}

	@GetMapping(value = "/circonscriptions/{code}", produces = "application/geo+json")
	public ResponseEntity<FeatureDto> circonscription(@PathVariable String code) {
		return ResponseEntity.of(service.feature(code));
	}

	/** Circonscriptions d'un département, paginées : {@code ?page=0&size=20} (size plafonnée à 100 par Spring). */
	@GetMapping("/departements/{code}/circonscriptions")
	public PagedModel<DeputeCirconscriptionDto> circonscriptionsDuDepartement(@PathVariable String code,
			@PageableDefault(size = 20) Pageable pageable) {
		return new PagedModel<>(service.parDepartement(code, pageable));
	}

	@GetMapping("/deputes")
	public List<DeputeCirconscriptionDto> deputes(@RequestParam(defaultValue = "false") boolean avecControverses) {
		return service.deputes(avecControverses);
	}
}
