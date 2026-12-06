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
}
