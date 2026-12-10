package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.ReservationDTO;
import tn.esprit.autoloc.dto.ReservationResponseDTO;
import tn.esprit.autoloc.dto.ReservationWithContratRequestDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.ReservationMapper;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ReservationServiceImpl implements IReservationService {

    private final IReservationRepository reservationRepository;
    private final IClientRepository clientRepository;
    private final IVehiculeRepository vehiculeRepository;
    private final IContratRepository contratRepository;
    private final ReservationMapper reservationMapper;

    @Override
    public ReservationDTO create(ReservationDTO reservationDTO) {
        if (reservationDTO.getIdReservation() != null) {
            throw new IllegalArgumentException("Une nouvelle réservation ne doit pas avoir d'identifiant");
        }
        if (reservationDTO.getDateFin() != null && reservationDTO.getDateDebut() != null &&
                reservationDTO.getDateFin().isBefore(reservationDTO.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }

        Client client = clientRepository.findById(reservationDTO.getClientId())
                .orElseThrow(() -> new ResourceNotFoundException("Client", reservationDTO.getClientId()));

        Vehicule vehicule = vehiculeRepository.findById(reservationDTO.getVehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicule", reservationDTO.getVehiculeId()));

        Reservation reservation = reservationMapper.toEntity(reservationDTO);
        reservation.setClient(client);
        reservation.setVehicule(vehicule);

        Reservation saved = reservationRepository.save(reservation);
        return reservationMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationDTO findById(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
        return reservationMapper.toDto(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationDTO> findAll() {
        return reservationMapper.toDtoList(reservationRepository.findAll());
    }

    @Override
    public ReservationDTO update(Long id, ReservationDTO reservationDTO) {
        Reservation existing = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));

        if (reservationDTO.getDateFin() != null && reservationDTO.getDateDebut() != null &&
                reservationDTO.getDateFin().isBefore(reservationDTO.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }

        existing.setDateDebut(reservationDTO.getDateDebut());
        existing.setDateFin(reservationDTO.getDateFin());
        existing.setStatut(reservationDTO.getStatut());

        if (reservationDTO.getClientId() != null) {
            Client client = clientRepository.findById(reservationDTO.getClientId())
                    .orElseThrow(() -> new ResourceNotFoundException("Client", reservationDTO.getClientId()));
            existing.setClient(client);
        }

        if (reservationDTO.getVehiculeId() != null) {
            Vehicule vehicule = vehiculeRepository.findById(reservationDTO.getVehiculeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicule", reservationDTO.getVehiculeId()));
            existing.setVehicule(vehicule);
        }

        Reservation updated = reservationRepository.save(existing);
        return reservationMapper.toDto(updated);
    }

    @Override
    public void deleteById(Long id) {
        if (!reservationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Reservation", id);
        }
        reservationRepository.deleteById(id);
    }

    @Override
    public ReservationResponseDTO affecterReservationAClient(Long idReservation, String nom, String prenom) {
        Reservation reservation = reservationRepository.findById(idReservation)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", idReservation));

        Client client = clientRepository.findByNomIgnoreCaseAndPrenomIgnoreCase(nom.trim(), prenom.trim())
                .orElseGet(() -> clientRepository.findByNomAndPrenom(nom.trim(), prenom.trim())
                        .orElseThrow(() -> new ResourceNotFoundException("Client introuvable avec le nom '" + nom + "' et prénom '" + prenom + "'")));

        reservation.setClient(client);
        Reservation saved = reservationRepository.save(reservation);
        return reservationMapper.toResponseDto(saved);
    }

    @Override
    public ReservationResponseDTO creerReservationEtContratAssocie(ReservationWithContratRequestDTO requestDTO) {
        if (requestDTO.getDateFin() != null && requestDTO.getDateDebut() != null &&
                requestDTO.getDateFin().isBefore(requestDTO.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }

        Client client = clientRepository.findById(requestDTO.getClientId())
                .orElseThrow(() -> new ResourceNotFoundException("Client", requestDTO.getClientId()));

        Vehicule vehicule = vehiculeRepository.findById(requestDTO.getVehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicule", requestDTO.getVehiculeId()));

        Reservation reservation = new Reservation();
        reservation.setDateDebut(requestDTO.getDateDebut());
        reservation.setDateFin(requestDTO.getDateFin());
        reservation.setStatut(requestDTO.getStatut() != null ? requestDTO.getStatut() : StatutReservation.CONFIRMEE);
        reservation.setClient(client);
        reservation.setVehicule(vehicule);

        Reservation savedReservation = reservationRepository.save(reservation);

        Contrat contrat = new Contrat();
        contrat.setDateSignature(requestDTO.getDateSignature() != null ? requestDTO.getDateSignature() : LocalDate.now());
        contrat.setValide(requestDTO.getValide() != null ? requestDTO.getValide() : true);
        contrat.setReservation(savedReservation);

        if (requestDTO.getMontantTotal() != null) {
            contrat.setMontantTotal(requestDTO.getMontantTotal());
        } else if (vehicule.getTarifJournalier() != null) {
            long days = ChronoUnit.DAYS.between(requestDTO.getDateDebut(), requestDTO.getDateFin());
            if (days <= 0) days = 1;
            contrat.setMontantTotal(vehicule.getTarifJournalier().multiply(BigDecimal.valueOf(days)));
        } else {
            contrat.setMontantTotal(BigDecimal.ZERO);
        }

        Contrat savedContrat = contratRepository.save(contrat);
        savedReservation.setContrat(savedContrat);

        return reservationMapper.toResponseDto(savedReservation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationDTO> findByClientAndVehiculeAndDateFinBetween(
            Long idClient, Long idVehicule, LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException("Les dates de début et de fin sont obligatoires");
        }
        if (dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }
        return reservationMapper.toDtoList(
                reservationRepository.findByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDesc(
                        idClient, idVehicule, dateDebut, dateFin));
    }
}
