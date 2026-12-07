package fr.carte.back.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.carte.back.dto.ControverseAdminDto;
import fr.carte.back.service.AdminControverseService;

/** Validation des controverses proposées automatiquement. Tout est réservé au rôle ADMIN. */
@RestController
@RequestMapping("/api/admin/controverses")
public class AdminControverseController {

	private final AdminControverseService service;

	public AdminControverseController(AdminControverseService service) {
		this.service = service;
	}

	/** Par défaut, les controverses en attente de validation. */
	@GetMapping
	public List<ControverseAdminDto> lister(@RequestParam(defaultValue = "false") boolean publiee) {
		return service.lister(publiee);
	}

	/** Publie la controverse. */
	@PatchMapping("/{id}")
	public ResponseEntity<Void> valider(@PathVariable Long id) {
		service.valider(id);
		return ResponseEntity.noContent().build();
	}

	/** Rejette (supprime) la controverse. */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> rejeter(@PathVariable Long id) {
		service.rejeter(id);
		return ResponseEntity.noContent().build();
	}
}
