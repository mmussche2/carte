package fr.carte.back.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.carte.back.entity.Depute;

public interface DeputeRepository extends JpaRepository<Depute, String> {
}
