package fr.carte.back.dto;

/** Circonscription proche d'un point, avec la distance (0 si le point est à l'intérieur). */
public record ProcheDto(DeputeCirconscriptionDto circonscription, double distanceKm) {
}
