package tn.esprit.autoloc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import tn.esprit.autoloc.domain.*;
import tn.esprit.autoloc.dto.*;
import tn.esprit.autoloc.mapper.*;
import tn.esprit.autoloc.repository.*;
import tn.esprit.autoloc.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class Atelier9QueriesTest {

    @Mock private IContratRepository contratRepository;
    @Mock private IReservationRepository reservationRepository;
    @Mock private IAgenceRepository agenceRepository;
    @Mock private IVehiculeRepository vehiculeRepository;
    @Mock private IClientRepository clientRepository;
    @Mock private IEquipementRepository equipementRepository;
    @Mock private IMaintenanceRepository maintenanceRepository;

    private ContratServiceImpl contratService;
    private ReservationServiceImpl reservationService;
    private AgenceServiceImpl agenceService;
    private VehiculeServiceImpl vehiculeService;
    private ClientServiceImpl clientService;

    @BeforeEach
    void setUp() {
        contratService = new ContratServiceImpl(contratRepository, reservationRepository, new ContratMapper());
        reservationService = new ReservationServiceImpl(
                reservationRepository, clientRepository, vehiculeRepository, contratRepository, new ReservationMapper());
        agenceService = new AgenceServiceImpl(agenceRepository, new AgenceMapper());
        vehiculeService = new VehiculeServiceImpl(
                vehiculeRepository, agenceRepository, equipementRepository, maintenanceRepository, new VehiculeMapper());
        clientService = new ClientServiceImpl(clientRepository, new ClientMapper());
    }

    @Test
    void testFindContratsByClientNomAndPrenom() {
        Reservation res = new Reservation();
        res.setIdReservation(10L);

        Contrat contrat = new Contrat();
        contrat.setIdContrat(100L);
        contrat.setDateSignature(LocalDate.of(2026, 12, 1));
        contrat.setMontantTotal(new BigDecimal("350.00"));
        contrat.setValide(true);
        contrat.setReservation(res);

        when(contratRepository.findByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCase("oues", "ferdaous"))
                .thenReturn(List.of(contrat));

        List<ContratDTO> result = contratService.findByClientNomAndPrenom(" oues ", " ferdaous ");
        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getIdContrat());
        assertEquals(10L, result.get(0).getReservationId());
    }

    @Test
    void testFindReservationsByClientAndVehiculeAndDateFinBetween() {
        LocalDate d1 = LocalDate.of(2026, 12, 1);
        LocalDate d2 = LocalDate.of(2026, 12, 31);

        Reservation r1 = new Reservation();
        r1.setIdReservation(2L);
        r1.setDateDebut(LocalDate.of(2026, 12, 20));
        r1.setDateFin(LocalDate.of(2026, 12, 25));
        r1.setStatut(StatutReservation.CONFIRMEE);

        when(reservationRepository.findByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDesc(1L, 1L, d1, d2))
                .thenReturn(List.of(r1));

        List<ReservationDTO> result = reservationService.findByClientAndVehiculeAndDateFinBetween(1L, 1L, d1, d2);
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getIdReservation());

        assertThrows(IllegalArgumentException.class,
                () -> reservationService.findByClientAndVehiculeAndDateFinBetween(1L, 1L, d2, d1));
    }

    @Test
    void testFindAgencesByContratMontantGreaterThan() {
        Agence agence = new Agence();
        agence.setIdAgence(1L);
        agence.setNom("Agence Tunis Centre");
        agence.setVille("Tunis");

        when(agenceRepository.findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThan(new BigDecimal("200")))
                .thenReturn(List.of(agence));

        List<AgenceDTO> result = agenceService.findAgencesByContratMontantGreaterThan(new BigDecimal("200"));
        assertEquals(1, result.size());
        assertEquals("Agence Tunis Centre", result.get(0).getNom());
    }

    @Test
    void testFindVehiculesDisponibles() {
        LocalDate debut = LocalDate.of(2026, 12, 15);
        LocalDate fin = LocalDate.of(2026, 12, 20);

        Vehicule v = new Vehicule();
        v.setIdVehicule(5L);
        v.setImmatriculation("TUN-7777");
        v.setMarque("Peugeot");
        v.setModele("208");
        v.setCategorie(CategorieVehicule.CITADINE);
        v.setTarifJournalier(new BigDecimal("60.00"));
        v.setStatut(StatutVehicule.DISPONIBLE);

        when(vehiculeRepository.findVehiculesDisponibles("Tunis", CategorieVehicule.CITADINE, debut, fin))
                .thenReturn(List.of(v));

        List<VehiculeDTO> result = vehiculeService.findVehiculesDisponibles(" Tunis ", CategorieVehicule.CITADINE, debut, fin);
        assertEquals(1, result.size());
        assertEquals("TUN-7777", result.get(0).getImmatriculation());

        assertThrows(IllegalArgumentException.class,
                () -> vehiculeService.findVehiculesDisponibles("Tunis", CategorieVehicule.CITADINE, fin, debut));
    }

    @Test
    void testGetChiffreAffairesParAgence() {
        ChiffreAffairesAgenceDTO dto = new ChiffreAffairesAgenceDTO(1L, "Agence Tunis", "Tunis", null);
        assertEquals(BigDecimal.ZERO, dto.getChiffreAffaires());

        ChiffreAffairesAgenceDTO dto2 = new ChiffreAffairesAgenceDTO(2L, "Agence Sousse", "Sousse", new BigDecimal("1250.00"));
        when(agenceRepository.findChiffreAffairesParAgence()).thenReturn(List.of(dto2, dto));

        List<ChiffreAffairesAgenceDTO> result = agenceService.getChiffreAffairesParAgence();
        assertEquals(2, result.size());
        assertEquals(new BigDecimal("1250.00"), result.get(0).getChiffreAffaires());
    }

    @Test
    void testFindContratsArrivantAEcheanceSousNHeures() {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Africa/Tunis"));
        LocalDate debut = now.toLocalDate();
        LocalDate limite = now.plusHours(48).toLocalDate();

        Contrat c = new Contrat();
        c.setIdContrat(7L);
        c.setMontantTotal(new BigDecimal("180.00"));
        c.setValide(true);

        when(contratRepository.findContratsArrivantAEcheance(debut, limite)).thenReturn(List.of(c));

        List<ContratDTO> result = contratService.findContratsArrivantAEcheanceSousNHeures(48);
        assertEquals(1, result.size());
        assertEquals(7L, result.get(0).getIdContrat());

        assertThrows(IllegalArgumentException.class,
                () -> contratService.findContratsArrivantAEcheanceSousNHeures(0));
    }

    @Test
    void testFindTop5Clients() {
        Client c1 = new Client();
        c1.setIdClient(1L);
        c1.setNom("Oueslati");
        c1.setPrenom("Ferdaous");
        c1.setReservations(List.of(new Reservation(), new Reservation(), new Reservation()));

        when(clientRepository.findTopClientsByReservations(PageRequest.of(0, 5))).thenReturn(List.of(c1));

        List<ClientDTO> result = clientService.findTop5Clients();
        assertEquals(1, result.size());
        assertEquals(3, result.get(0).getNombreReservations());
    }
}
