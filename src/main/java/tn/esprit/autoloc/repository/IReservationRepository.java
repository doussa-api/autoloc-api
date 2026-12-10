package tn.esprit.autoloc.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;

public interface IReservationRepository extends JpaRepository<Reservation, Long> {

    // --- Méthodes existantes ---
    Optional<Reservation> findFirstByDateDebutAndDateFin(LocalDate dateDebut, LocalDate dateFin);

    List<Reservation> findByDateDebutAndDateFin(LocalDate dateDebut, LocalDate dateFin);

    // --- Ajouts pour VehiculeSchedulerService ---

    // Réservations encore actives dont la date de fin est dépassée
    List<Reservation> findByStatutAndDateFinBefore(StatutReservation statut, LocalDate date);

    // Le véhicule a-t-il une autre location en cours ?
    boolean existsByVehicule_IdVehiculeAndStatut(Long idVehicule, StatutReservation statut);

    // Keyword : Réservations d'un client pour un véhicule avec dateFin entre deux dates, triées par dateFin décroissant
    List<Reservation> findByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDesc(
            Long idClient,
            Long idVehicule,
            LocalDate dateDebut,
            LocalDate dateFin);
}