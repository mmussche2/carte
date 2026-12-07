package fr.carte.back.exception;

import java.util.List;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Réponses d'erreur centralisées au format {@link ProblemDetail} (RFC 9457).
 * Les exceptions Spring MVC courantes (JSON illisible, paramètre manquant, 404...) sont déjà
 * traduites par {@link ResponseEntityExceptionHandler} ; on enrichit seulement les erreurs de validation.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	/** Corps de requête invalide ({@code @Valid @RequestBody}) : liste les champs en erreur. */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		List<String> erreurs = ex.getBindingResult().getFieldErrors().stream()
				.map(e -> e.getField() + " : " + e.getDefaultMessage())
				.toList();
		return handleExceptionInternal(ex, avecErreurs(erreurs), headers, status, request);
	}

	/** Paramètre de requête ou de chemin invalide ({@code @DecimalMin}, {@code @Positive}...). */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<String> erreurs = ex.getParameterValidationResults().stream()
				.flatMap(r -> r.getResolvableErrors().stream()
						.map(MessageSourceResolvable::getDefaultMessage)
						.map(message -> r.getMethodParameter().getParameterName() + " : " + message))
				.toList();
		return handleExceptionInternal(ex, avecErreurs(erreurs), headers, status, request);
	}

	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail identifiantsRefuses(AuthenticationException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
	}

	@ExceptionHandler(DeputeIntrouvableException.class)
	ProblemDetail deputeIntrouvable(DeputeIntrouvableException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(ControverseIntrouvableException.class)
	ProblemDetail controverseIntrouvable(ControverseIntrouvableException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(TropDePropositionsException.class)
	ProblemDetail tropDePropositions(TropDePropositionsException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
	}

	private static ProblemDetail avecErreurs(List<String> erreurs) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Requête invalide");
		problem.setProperty("erreurs", erreurs);
		return problem;
	}
}
