package tn.esprit.autoloc.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.esprit.autoloc.domain.Contrat;

public interface IContratRepository extends JpaRepository<Contrat, Long> {

    // Contrats dont la date de fin de réservation est comprise entre debut et fin (bornes incluses)
    @EntityGraph(attributePaths = "reservation")
    List<Contrat> findByReservation_DateFinBetween(LocalDate debut, LocalDate fin);

    // Keyword : Contrats d'un client par nom et prénom
    @EntityGraph(attributePaths = {"reservation", "reservation.client"})
    List<Contrat> findByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCase(String nom, String prenom);

    // JPQL : Contrats arrivant à échéance sous N heures (entre dateDebut et dateLimite)
    @Query("""
           SELECT c FROM Contrat c
           JOIN FETCH c.reservation r
           WHERE r.dateFin BETWEEN :dateDebut AND :dateLimite
             AND r.statut NOT IN (
                 tn.esprit.autoloc.domain.StatutReservation.ANNULEE,
                 tn.esprit.autoloc.domain.StatutReservation.TERMINEE
             )
           ORDER BY r.dateFin ASC
           """)
    List<Contrat> findContratsArrivantAEcheance(
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateLimite") LocalDate dateLimite);
}