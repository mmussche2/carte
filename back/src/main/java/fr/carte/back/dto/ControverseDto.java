package fr.carte.back.dto;

import java.util.List;

/** Cas documenté : toujours au moins une source. */
public record ControverseDto(String date, String type, String statut, String resume, List<String> sources) {

	public ControverseDto {
		sources = sources == null ? List.of() : List.copyOf(sources);
	}
}
