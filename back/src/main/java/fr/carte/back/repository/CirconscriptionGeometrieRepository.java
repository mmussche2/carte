package fr.carte.back.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.locationtech.jts.geom.Point;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.carte.back.entity.CirconscriptionGeometrie;

public interface CirconscriptionGeometrieRepository extends JpaRepository<CirconscriptionGeometrie, String> {

	/** Code de la circonscription contenant le point (WGS84). */
	@Query("select g.code from CirconscriptionGeometrie g where st_intersects(g.geom, :point) = true")
	Optional<String> findCodeContenant(@Param("point") Point point);

	@Query("select g from CirconscriptionGeometrie g where g.code in :codes")
	List<CirconscriptionGeometrie> findByCodes(@Param("codes") Collection<String> codes);
}
