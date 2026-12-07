package fr.carte.back.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.carte.back.entity.Depute;

public interface DeputeRepository extends JpaRepository<Depute, String> {

	/** Identifiants des députés, les jamais vérifiés d'abord puis les vérifiés le moins récemment. */
	@Query(value = """
			SELECT d.id FROM depute d
			LEFT JOIN depute_verification v ON v.depute_id = d.id
			ORDER BY v.derniere_verification ASC NULLS FIRST, d.id
			LIMIT :limite
			""", nativeQuery = true)
	List<String> idsParAncienneteDeVerification(@Param("limite") int limite);

	/** Enregistre (ou met à jour) la date de dernière recherche automatique pour ce député. */
	@Modifying
	@Query(value = """
			INSERT INTO depute_verification (depute_id, derniere_verification) VALUES (:id, now())
			ON CONFLICT (depute_id) DO UPDATE SET derniere_verification = EXCLUDED.derniere_verification
			""", nativeQuery = true)
	void marquerVerifie(@Param("id") String id);
}
