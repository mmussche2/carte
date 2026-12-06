package fr.carte.back.entity;

import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Geometry;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vue sur la table circonscription limitée à la géométrie, pour ne la charger qu'à la demande. */
@Entity
@Immutable
@Table(name = "circonscription")
public class CirconscriptionGeometrie {

	@Id
	private String code;

	@JdbcTypeCode(SqlTypes.GEOMETRY)
	@Column(columnDefinition = "geometry(Geometry,4326)")
	private Geometry geom;

	@Formula("ST_AsGeoJSON(geom, 5)")
	private String geoJson;

	protected CirconscriptionGeometrie() {
	}

	public String getCode() {
		return code;
	}

	public Geometry getGeom() {
		return geom;
	}

	public String getGeoJson() {
		return geoJson;
	}
}
