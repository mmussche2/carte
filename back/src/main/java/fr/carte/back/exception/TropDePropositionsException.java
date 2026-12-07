package fr.carte.back.exception;

public class TropDePropositionsException extends RuntimeException {

	public TropDePropositionsException() {
		super("Trop de propositions depuis cette adresse, réessayez plus tard");
	}
}
