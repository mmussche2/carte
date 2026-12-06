package fr.carte.back.entity;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "groupe_politique")
public class GroupePolitique {

	@Id
	private String sigle;

	private String nom;

	private String couleur;

	protected GroupePolitique() {
	}

	public String getSigle() {
		return sigle;
	}

	public String getNom() {
		return nom;
	}

	public String getCouleur() {
		return couleur;
	}
}
