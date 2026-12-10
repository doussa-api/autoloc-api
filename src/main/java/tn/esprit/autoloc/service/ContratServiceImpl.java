package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.dto.ContratDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.ContratMapper;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ContratServiceImpl implements IContratService {

    private final IContratRepository contratRepository;
    private final IReservationRepository reservationRepository;
    private final ContratMapper contratMapper;

    @Override
    public ContratDTO create(ContratDTO contratDTO) {
        if (contratDTO.getIdContrat() != null) {
            throw new IllegalArgumentException("Un nouveau contrat ne doit pas avoir d'identifiant");
        }
        Reservation reservation = reservationRepository.findById(contratDTO.getReservationId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", contratDTO.getReservationId()));

        Contrat contrat = contratMapper.toEntity(contratDTO);
        contrat.setReservation(reservation);

        Contrat saved = contratRepository.save(contrat);
        return contratMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ContratDTO findById(Long id) {
        Contrat contrat = contratRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat", id));
        return contratMapper.toDto(contrat);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContratDTO> findAll() {
        return contratMapper.toDtoList(contratRepository.findAll());
    }

    @Override
    public ContratDTO update(Long id, ContratDTO contratDTO) {
        Contrat existing = contratRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat", id));

        existing.setDateSignature(contratDTO.getDateSignature());
        existing.setMontantTotal(contratDTO.getMontantTotal());
        existing.setValide(contratDTO.isValide());

        if (contratDTO.getReservationId() != null) {
            Reservation reservation = reservationRepository.findById(contratDTO.getReservationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation", contratDTO.getReservationId()));
            existing.setReservation(reservation);
        }

        Contrat updated = contratRepository.save(existing);
        return contratMapper.toDto(updated);
    }

    @Override
    public void deleteById(Long id) {
        if (!contratRepository.existsById(id)) {
            throw new ResourceNotFoundException("Contrat", id);
        }
        contratRepository.deleteById(id);
    }

    @Override
    public ContratDTO affecterContratAReservation(LocalDate dateSignature, LocalDate dateDebut, LocalDate dateFin) {
        Reservation reservation = reservationRepository.findFirstByDateDebutAndDateFin(dateDebut, dateFin)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation introuvable pour la période du " + dateDebut + " au " + dateFin));

        Contrat contrat = reservation.getContrat();
        if (contrat == null) {
            contrat = new Contrat();
            contrat.setReservation(reservation);
            contrat.setValide(true);
            if (reservation.getVehicule() != null && reservation.getVehicule().getTarifJournalier() != null) {
                long days = ChronoUnit.DAYS.between(dateDebut, dateFin);
                if (days <= 0) days = 1;
                contrat.setMontantTotal(reservation.getVehicule().getTarifJournalier().multiply(BigDecimal.valueOf(days)));
            } else {
                contrat.setMontantTotal(BigDecimal.ZERO);
            }
        }
        contrat.setDateSignature(dateSignature);
        Contrat saved = contratRepository.save(contrat);
        reservation.setContrat(saved);
        reservationRepository.save(reservation);

        return contratMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContratDTO> findByClientNomAndPrenom(String nom, String prenom) {
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()) {
            throw new IllegalArgumentException("Le nom et le prénom du client sont obligatoires");
        }
        return contratMapper.toDtoList(
                contratRepository.findByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCase(
                        nom.trim(), prenom.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContratDTO> findContratsArrivantAEcheanceSousNHeures(int heures) {
        if (heures <= 0) {
            throw new IllegalArgumentException("Le nombre d'heures doit être strictement positif");
        }
        LocalDateTime maintenant = LocalDateTime.now(ZoneId.of("Africa/Tunis"));
        LocalDate aujourdHui = maintenant.toLocalDate();
        LocalDate dateLimite = maintenant.plusHours(heures).toLocalDate();
        return contratMapper.toDtoList(
                contratRepository.findContratsArrivantAEcheance(aujourdHui, dateLimite));
    }
}
