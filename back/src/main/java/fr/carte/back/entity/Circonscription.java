package fr.carte.back.entity;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Circonscription sans sa géométrie (volumineuse) : voir {@link CirconscriptionGeometrie}. */
@Entity
@Immutable
@Table(name = "circonscription")
public class Circonscription {

	@Id
	private String code;

	private String nom;

	@Column(name = "code_departement")
	private String codeDepartement;

	@Column(name = "nom_departement")
	private String nomDepartement;

	/** Null pour un siège sans député connu. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "depute_id")
	private Depute depute;

	protected Circonscription() {
	}

	public String getCode() {
		return code;
	}

	public String getNom() {
		return nom;
	}

	public String getCodeDepartement() {
		return codeDepartement;
	}

	public String getNomDepartement() {
		return nomDepartement;
	}

	public Depute getDepute() {
		return depute;
	}
}
