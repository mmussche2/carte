package fr.carte.back.entity;

import java.util.LinkedHashSet;
import java.util.Set;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Cas documenté : toujours au moins une source. */
@Entity
@Immutable
@Table(name = "controverse")
public class Controverse {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "depute_id")
	private Depute depute;

	@Column(name = "date_evenement")
	private String dateEvenement;

	private String type;

	private String statut;

	@Column(name = "resume")
	private String resume;

	@ElementCollection
	@CollectionTable(name = "controverse_source", joinColumns = @JoinColumn(name = "controverse_id"))
	@Column(name = "url")
	private Set<String> sources = new LinkedHashSet<>();

	protected Controverse() {
	}

	public Controverse(Depute depute, String dateEvenement, String type, String statut, String resume,
			Set<String> sources) {
		this.depute = depute;
		this.dateEvenement = dateEvenement;
		this.type = type;
		this.statut = statut;
		this.resume = resume;
		this.sources = sources;
	}

	public Long getId() {
		return id;
	}

	public String getDateEvenement() {
		return dateEvenement;
	}

	public String getType() {
		return type;
	}

	public String getStatut() {
		return statut;
	}

	public String getResume() {
		return resume;
	}

	public Set<String> getSources() {
		return sources;
	}
}
