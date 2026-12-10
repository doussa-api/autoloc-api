package tn.esprit.autoloc.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.autoloc.domain.Agence;
import tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO;

import java.math.BigDecimal;
import java.util.List;

public interface IAgenceRepository extends JpaRepository<Agence, Long> {

    // Keyword : Agences ayant au moins un contrat dont le montant total est supérieur au montant donné
    List<Agence> findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThan(BigDecimal montant);

    // JPQL : Chiffre d'affaires (somme des montants de contrats) par agence
    @Query("""
           SELECT new tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO(
               a.idAgence,
               a.nom,
               a.ville,
               SUM(c.montantTotal)
           )
           FROM Agence a
           LEFT JOIN a.vehicules v
           LEFT JOIN v.reservations r
           LEFT JOIN r.contrat c
           GROUP BY a.idAgence, a.nom, a.ville
           ORDER BY SUM(c.montantTotal) DESC
           """)
    List<ChiffreAffairesAgenceDTO> findChiffreAffairesParAgence();
}
