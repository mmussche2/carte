package fr.carte.back.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.carte.back.entity.Controverse;

public interface DeputeControverseRepository extends JpaRepository<Controverse, Long> {
}
