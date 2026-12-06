package fr.carte.back.exception;

public class DeputeIntrouvableException extends RuntimeException {

	public DeputeIntrouvableException(String id) {
		super("Député introuvable : " + id);
	}
}
