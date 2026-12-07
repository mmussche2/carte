package fr.carte.back.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.carte.back.dto.ControverseDto;
import fr.carte.back.dto.ControverseRequest;
import fr.carte.back.service.ControverseService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class ControverseController {

	private final ControverseService service;

	public ControverseController(ControverseService service) {
		this.service = service;
	}

	/** Ajoute une controverse sourcée à un député (rôle ADMIN requis, cf. SecurityConfig). */
	@PostMapping("/deputes/{id}/controverses")
	public ResponseEntity<ControverseDto> creer(@PathVariable String id, @Valid @RequestBody ControverseRequest requete) {
		return ResponseEntity.created(URI.create("/api/deputes/" + id)).body(service.creer(id, requete));
	}

	/**
	 * Proposition ouverte à tous (sans compte) : la controverse reste invisible jusqu'à validation par un admin.
	 * L'IP vient de {@code X-Forwarded-For}, posé par nginx (le back n'est pas exposé directement).
	 */
	@PostMapping("/deputes/{id}/controverses/propositions")
	public ResponseEntity<Void> proposer(@PathVariable String id, @Valid @RequestBody ControverseRequest requete,
			HttpServletRequest http) {
		String forwarded = http.getHeader("X-Forwarded-For");
		String ip = forwarded == null || forwarded.isBlank() ? http.getRemoteAddr() : forwarded.split(",")[0].strip();
		service.proposer(id, requete, ip);
		return ResponseEntity.accepted().build();
	}
}
