package tn.esprit.autoloc.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.autoloc.domain.Client;

import java.util.List;
import java.util.Optional;

public interface IClientRepository extends JpaRepository<Client, Long> {
    Optional<Client> findByNomIgnoreCaseAndPrenomIgnoreCase(String nom, String prenom);
    Optional<Client> findByNomAndPrenom(String nom, String prenom);

    // JPQL : Top N (5) des clients par nombre de réservations
    @Query("SELECT c FROM Client c ORDER BY SIZE(c.reservations) DESC")
    List<Client> findTopClientsByReservations(Pageable pageable);
}
