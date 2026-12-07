package fr.carte.back.entity;

import java.util.LinkedHashSet;
import java.util.Set;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.SQLRestriction;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "depute")
public class Depute {

	@Id
	private String id;

	private String civilite;

	private String prenom;

	private String nom;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "groupe_sigle")
	private GroupePolitique groupe;

	/** Seules les controverses publiées sont visibles ; les propositions automatiques attendent une validation. */
	@OneToMany(mappedBy = "depute")
	@SQLRestriction("publiee = true")
	private Set<Controverse> controverses = new LinkedHashSet<>();

	protected Depute() {
	}

	public String getId() {
		return id;
	}

	public String getCivilite() {
		return civilite;
	}

	public String getPrenom() {
		return prenom;
	}

	public String getNom() {
		return nom;
	}

	/** Null si le député n'a pas de groupe. */
	public GroupePolitique getGroupe() {
		return groupe;
	}

	public Set<Controverse> getControverses() {
		return controverses;
	}
}
