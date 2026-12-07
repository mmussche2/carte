package fr.carte.back.service;

import java.util.LinkedHashSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.carte.back.dto.ControverseDto;
import fr.carte.back.dto.ControverseRequest;
import fr.carte.back.entity.Controverse;
import fr.carte.back.entity.Depute;
import fr.carte.back.exception.DeputeIntrouvableException;
import fr.carte.back.mapper.CirconscriptionMapper;
import fr.carte.back.repository.DeputeControverseRepository;
import fr.carte.back.repository.DeputeRepository;

@Service
@Transactional(readOnly = true)
public class ControverseService {

	private final DeputeRepository deputes;
	private final DeputeControverseRepository controverses;
	private final CirconscriptionMapper mapper;
	private final PropositionRateLimiter limiteur;

	public ControverseService(DeputeRepository deputes, DeputeControverseRepository controverses,
			CirconscriptionMapper mapper, PropositionRateLimiter limiteur) {
		this.deputes = deputes;
		this.controverses = controverses;
		this.mapper = mapper;
		this.limiteur = limiteur;
	}

	/** Ajoute une controverse (avec ses sources) à un député. */
	@Transactional
	public ControverseDto creer(String deputeId, ControverseRequest requete) {
		Depute depute = deputes.findById(deputeId).orElseThrow(() -> new DeputeIntrouvableException(deputeId));
		Controverse controverse = new Controverse(depute, requete.date(), requete.type().strip(),
				requete.statut().strip(), requete.resume().strip(), new LinkedHashSet<>(requete.sources()));
		return mapper.toDto(controverses.save(controverse));
	}

	/**
	 * Proposition d'un utilisateur non enregistré : enregistrée non publiée, en attente de validation par un admin.
	 * Limitée par adresse IP.
	 */
	@Transactional
	public void proposer(String deputeId, ControverseRequest requete, String ip) {
		limiteur.verifier(ip);
		Depute depute = deputes.findById(deputeId).orElseThrow(() -> new DeputeIntrouvableException(deputeId));
		controverses.save(new Controverse(depute, requete.date(), requete.type().strip(), requete.statut().strip(),
				requete.resume().strip(), new LinkedHashSet<>(requete.sources()), false,
				Controverse.ORIGINE_UTILISATEUR));
	}
}
