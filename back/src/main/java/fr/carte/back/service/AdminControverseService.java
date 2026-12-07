package fr.carte.back.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.carte.back.dto.ControverseAdminDto;
import fr.carte.back.exception.ControverseIntrouvableException;
import fr.carte.back.mapper.CirconscriptionMapper;
import fr.carte.back.repository.DeputeControverseRepository;

/** Modération des controverses proposées par la mise à jour automatique. */
@Service
@Transactional(readOnly = true)
public class AdminControverseService {

	private final DeputeControverseRepository controverses;
	private final CirconscriptionMapper mapper;

	public AdminControverseService(DeputeControverseRepository controverses, CirconscriptionMapper mapper) {
		this.controverses = controverses;
		this.mapper = mapper;
	}

	public List<ControverseAdminDto> lister(boolean publiee) {
		return controverses.findByPubliee(publiee).stream()
				.sorted(Comparator.comparing(c -> c.getDepute().getId()))
				.map(mapper::toAdminDto)
				.toList();
	}

	@Transactional
	public void valider(Long id) {
		if (controverses.publier(id) == 0) {
			throw new ControverseIntrouvableException(id);
		}
	}

	@Transactional
	public void rejeter(Long id) {
		if (controverses.supprimer(id) == 0) {
			throw new ControverseIntrouvableException(id);
		}
	}
}
