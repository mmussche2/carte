package fr.carte.back.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.carte.back.entity.Circonscription;

public interface CirconscriptionRepository extends JpaRepository<Circonscription, String> {

	String GRAPHE = "depute.controverses.sources";

	/** Circonscriptions avec député, groupe et controverses (sans géométrie). */
	@Query("select c from Circonscription c order by c.code")
	@EntityGraph(attributePaths = { "depute.groupe", GRAPHE })
	List<Circonscription> findAllAvecDepute();

	@Query("select c from Circonscription c where upper(c.depute.groupe.sigle) = upper(:groupe) order by c.code")
	@EntityGraph(attributePaths = { "depute.groupe", GRAPHE })
	List<Circonscription> findByGroupe(@Param("groupe") String groupe);

	/**
	 * Codes d'une page de circonscriptions d'un département. Pagination sur les seuls codes : le graphe
	 * (collections) est chargé ensuite via {@link #findByCodeIn}, sinon Hibernate paginerait en mémoire.
	 */
	@Query(value = "select c.code from Circonscription c where upper(c.codeDepartement) = upper(:departement)",
			countQuery = "select count(c) from Circonscription c where upper(c.codeDepartement) = upper(:departement)")
	Page<String> findCodesByDepartement(@Param("departement") String departement, Pageable pageable);

	@EntityGraph(attributePaths = { "depute.groupe", GRAPHE })
	Optional<Circonscription> findByCodeIgnoreCase(String code);

	@EntityGraph(attributePaths = { "depute.groupe", GRAPHE })
	List<Circonscription> findByCodeIn(List<String> codes);

	/** Code des circonscriptions à moins de {@code metres} du point (WGS84), avec leur distance. */
	@Query(nativeQuery = true, value = """
			SELECT c.code AS code,
			       ST_Distance(c.geom::geography, p.pt) / 1000.0 AS "distanceKm"
			FROM circonscription c
			CROSS JOIN LATERAL (SELECT ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography AS pt) p
			WHERE ST_DWithin(c.geom::geography, p.pt, :metres)
			ORDER BY "distanceKm", c.code
			""")
	List<Proche> findProches(@Param("lon") double lon, @Param("lat") double lat, @Param("metres") double metres);

	interface Proche {

		String getCode();

		double getDistanceKm();
	}
}
