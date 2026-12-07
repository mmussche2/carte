package fr.carte.back.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.carte.back.entity.Controverse;

public interface DeputeControverseRepository extends JpaRepository<Controverse, Long> {

	/** Toutes les controverses d'un député, publiées ou non (sert à dédupliquer les propositions automatiques). */
	@EntityGraph(attributePaths = "sources")
	List<Controverse> findByDeputeId(String deputeId);

	/** Controverses publiées ou en attente de validation, avec leur député et leurs sources. */
	@EntityGraph(attributePaths = { "depute", "sources" })
	List<Controverse> findByPubliee(boolean publiee);

	/** Entité {@code @Immutable} : la validation passe par une mise à jour native. Retourne le nombre de lignes modifiées. */
	@Modifying
	@Query(value = "UPDATE controverse SET publiee = TRUE WHERE id = :id", nativeQuery = true)
	int publier(@Param("id") Long id);

	/** Supprime la controverse ; ses sources partent en cascade (contrainte de base). */
	@Modifying
	@Query(value = "DELETE FROM controverse WHERE id = :id", nativeQuery = true)
	int supprimer(@Param("id") Long id);
}
