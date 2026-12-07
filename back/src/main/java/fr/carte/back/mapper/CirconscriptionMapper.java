package fr.carte.back.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import fr.carte.back.dto.CirconscriptionDto;
import fr.carte.back.dto.ControverseAdminDto;
import fr.carte.back.dto.ControverseDto;
import fr.carte.back.dto.DeputeCirconscriptionDto;
import fr.carte.back.dto.DeputeDto;
import fr.carte.back.dto.FeatureDto;
import fr.carte.back.entity.Circonscription;
import fr.carte.back.entity.Controverse;
import fr.carte.back.entity.Depute;
import fr.carte.back.entity.GroupePolitique;
import tools.jackson.databind.json.JsonMapper;

/** Entités JPA -> DTO. */
@Component
public class CirconscriptionMapper {

	private final JsonMapper jsonMapper;

	public CirconscriptionMapper(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@SuppressWarnings("unchecked")
	public FeatureDto toFeature(Circonscription c, String geoJson) {
		CirconscriptionDto props = new CirconscriptionDto(c.getCode(), c.getNom(), c.getCodeDepartement(),
				c.getNomDepartement(), toDto(c.getDepute()));
		return new FeatureDto("Feature", props, jsonMapper.readValue(geoJson, Map.class));
	}

	public DeputeCirconscriptionDto toDeputeCirconscription(Circonscription c) {
		return new DeputeCirconscriptionDto(toDto(c.getDepute()), c.getCode(), c.getNom(), c.getNomDepartement());
	}

	/** Null si la circonscription n'a pas de député. */
	public DeputeDto toDto(Depute d) {
		if (d == null) {
			return null;
		}
		GroupePolitique g = d.getGroupe();
		List<ControverseDto> controverses = d.getControverses().stream()
				.sorted(Comparator.comparing(Controverse::getDateEvenement))
				.map(this::toDto)
				.toList();
		return new DeputeDto(d.getId(), d.getCivilite(), d.getPrenom(), d.getNom(),
				g == null ? null : g.getSigle(), g == null ? null : g.getNom(), g == null ? null : g.getCouleur(),
				controverses);
	}

	/** Le député de la controverse doit être chargé (graphe du repository). */
	public ControverseAdminDto toAdminDto(Controverse c) {
		Depute d = c.getDepute();
		return new ControverseAdminDto(c.getId(), d.getId(), d.getPrenom() + " " + d.getNom(), c.getDateEvenement(),
				c.getType(), c.getStatut(), c.getResume(), c.getSources().stream().sorted().toList(), c.isPubliee(),
				c.getOrigine());
	}

	public ControverseDto toDto(Controverse c) {
		return new ControverseDto(c.getDateEvenement(), c.getType(), c.getStatut(), c.getResume(),
				c.getSources().stream().sorted().toList());
	}
}
