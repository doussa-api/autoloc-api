package tn.esprit.autoloc.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import tn.esprit.autoloc.domain.Contrat;

public interface IContratRepository extends JpaRepository<Contrat, Long> {

    // Contrats dont la date de fin de réservation est comprise entre debut et fin (bornes incluses)
    @EntityGraph(attributePaths = "reservation")
    List<Contrat> findByReservation_DateFinBetween(LocalDate debut, LocalDate fin);
}