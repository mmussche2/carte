package fr.carte.back.exception;

/** Échec de la recherche de casseroles auprès de Claude (refus, réponse inexploitable, erreur d'API). */
public class RechercheCasserolesException extends RuntimeException {

	public RechercheCasserolesException(String message) {
		super(message);
	}

	public RechercheCasserolesException(String message, Throwable cause) {
		super(message, cause);
	}
}
