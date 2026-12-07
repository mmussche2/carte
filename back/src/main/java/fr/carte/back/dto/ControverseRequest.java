package fr.carte.back.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Création ou proposition d'une controverse : une controverse sans source n'est pas acceptée. */
public record ControverseRequest(
		@NotBlank @Pattern(regexp = "\\d{4}(-\\d{2}-\\d{2})?", message = "doit être au format AAAA ou AAAA-MM-JJ") String date,
		@NotBlank @Size(max = 100) String type,
		@NotBlank @Size(max = 1000) String statut,
		@NotBlank @Size(max = 4000) String resume,
		@NotEmpty @Size(max = 10) List<@NotBlank @Size(max = 500) @Pattern(regexp = "https?://\\S+", message = "doit être une URL http(s)") String> sources) {
}
