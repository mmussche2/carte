package fr.carte.back.exception;

public class ControverseIntrouvableException extends RuntimeException {

	public ControverseIntrouvableException(Long id) {
		super("Controverse introuvable : " + id);
	}
}
