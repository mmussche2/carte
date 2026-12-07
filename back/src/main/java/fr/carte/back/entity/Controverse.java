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

	private boolean publiee = true;

	/** {@code manuelle} (saisie admin), {@code auto} (mise à jour quotidienne) ou {@code utilisateur} (proposition anonyme). */
	private String origine = ORIGINE_MANUELLE;

	public static final String ORIGINE_MANUELLE = "manuelle";
	public static final String ORIGINE_AUTO = "auto";
	public static final String ORIGINE_UTILISATEUR = "utilisateur";

	protected Controverse() {
	}

	/** Controverse saisie par un admin : publiée immédiatement. */
	public Controverse(Depute depute, String dateEvenement, String type, String statut, String resume,
			Set<String> sources) {
		this(depute, dateEvenement, type, statut, resume, sources, true, ORIGINE_MANUELLE);
	}

	public Controverse(Depute depute, String dateEvenement, String type, String statut, String resume,
			Set<String> sources, boolean publiee, String origine) {
		this.depute = depute;
		this.dateEvenement = dateEvenement;
		this.type = type;
		this.statut = statut;
		this.resume = resume;
		this.sources = sources;
		this.publiee = publiee;
		this.origine = origine;
	}

	public Long getId() {
		return id;
	}

	public Depute getDepute() {
		return depute;
	}

	public boolean isPubliee() {
		return publiee;
	}

	public String getOrigine() {
		return origine;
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
