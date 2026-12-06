package fr.carte.back.dto;

/** Député avec sa circonscription, sans géométrie (réponse légère). */
public record DeputeCirconscriptionDto(DeputeDto depute, String codeCirconscription, String nomCirconscription,
		String nomDepartement) {
}
