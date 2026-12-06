package fr.carte.back.dto;

/** Propriétés d'une feature GeoJSON ; {@code depute} est null pour un siège sans député connu. */
public record CirconscriptionDto(String codeCirconscription, String nomCirconscription, String codeDepartement,
		String nomDepartement, DeputeDto depute) {
}
