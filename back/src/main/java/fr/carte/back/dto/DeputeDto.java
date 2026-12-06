package fr.carte.back.dto;

import java.util.List;

public record DeputeDto(String id, String civilite, String prenom, String nom, String groupe, String groupeNom,
		String couleur, List<ControverseDto> controverses) {

	public DeputeDto {
		controverses = controverses == null ? List.of() : List.copyOf(controverses);
	}
}
