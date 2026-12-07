package fr.carte.back.dto;

import java.util.List;

/** Vue admin d'une controverse : identifie le député et indique son état de validation. */
public record ControverseAdminDto(Long id, String deputeId, String deputeNom, String date, String type, String statut,
		String resume, List<String> sources, boolean publiee, String origine) {

	public ControverseAdminDto {
		sources = sources == null ? List.of() : List.copyOf(sources);
	}
}
