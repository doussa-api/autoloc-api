package tn.esprit.autoloc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.autoloc.domain.*;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.service.scheduler.ContratEcheanceSchedulerService;
import tn.esprit.autoloc.service.scheduler.VehiculeSchedulerService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SchedulerServicesTest {

    private static final String ZONE = "Africa/Tunis";

    @Mock
    private IContratRepository contratRepository;

    @Mock
    private IReservationRepository reservationRepository;

    @Mock
    private IVehiculeRepository vehiculeRepository;

    @InjectMocks
    private ContratEcheanceSchedulerService contratSchedulerService;

    @InjectMocks
    private VehiculeSchedulerService vehiculeSchedulerService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(contratSchedulerService, "zone", ZONE);
        ReflectionTestUtils.setField(vehiculeSchedulerService, "zone", ZONE);
    }

    @Test
    void testCronExpressionsAreValid() {
        CronExpression contratCron = CronExpression.parse("0 0 7 * * MON-FRI");
        LocalDateTime nextContratRun = contratCron.next(LocalDateTime.of(2026, 12, 1, 6, 0));
        assertEquals(LocalDateTime.of(2026, 12, 1, 7, 0), nextContratRun);

        // Samedi -> doit sauter au lundi suivant
        LocalDateTime nextWeekdayRun = contratCron.next(LocalDateTime.of(2026, 12, 5, 6, 0));
        assertEquals(LocalDateTime.of(2026, 12, 7, 7, 0), nextWeekdayRun);

        CronExpression vehiculeCron = CronExpression.parse("0 0 1 * * *");
        LocalDateTime nextVehiculeRun = vehiculeCron.next(LocalDateTime.of(2026, 12, 1, 0, 30));
        assertEquals(LocalDateTime.of(2026, 12, 1, 1, 0), nextVehiculeRun);
    }

    @Test
    void testIdentifierContratsProchesEcheance() {
        LocalDate aujourdHui = LocalDate.now(ZoneId.of(ZONE));
        LocalDate limite = aujourdHui.plusDays(2);

        Reservation reservation = new Reservation();
        reservation.setIdReservation(10L);
        reservation.setDateDebut(aujourdHui.minusDays(3));
        reservation.setDateFin(aujourdHui.plusDays(1));
        reservation.setStatut(StatutReservation.CONFIRMEE);

        Contrat contrat = new Contrat();
        contrat.setIdContrat(20L);
        contrat.setDateSignature(aujourdHui.minusDays(3));
        contrat.setMontantTotal(new BigDecimal("240.00"));
        contrat.setValide(true);
        contrat.setReservation(reservation);

        when(contratRepository.findByReservation_DateFinBetween(aujourdHui, limite))
                .thenReturn(List.of(contrat));

        assertDoesNotThrow(() -> contratSchedulerService.identifierContratsProchesEcheance());
        verify(contratRepository, times(1))
                .findByReservation_DateFinBetween(aujourdHui, limite);
    }

    @Test
    void testLibererVehiculesFinLocationRemetDisponibleEtTermineReservation() {
        LocalDate aujourdHui = LocalDate.now(ZoneId.of(ZONE));

        Vehicule vehicule = new Vehicule();
        vehicule.setIdVehicule(1L);
        vehicule.setImmatriculation("TUN-1234");
        vehicule.setStatut(StatutVehicule.LOUE);

        Reservation reservation = new Reservation();
        reservation.setIdReservation(1L);
        reservation.setDateDebut(aujourdHui.minusDays(5));
        reservation.setDateFin(aujourdHui.minusDays(1));
        reservation.setStatut(StatutReservation.CONFIRMEE);
        reservation.setVehicule(vehicule);

        when(reservationRepository.findByStatutAndDateFinBefore(StatutReservation.CONFIRMEE, aujourdHui))
                .thenReturn(List.of(reservation));
        when(reservationRepository.existsByVehicule_IdVehiculeAndStatut(1L, StatutReservation.CONFIRMEE))
                .thenReturn(false);

        vehiculeSchedulerService.libererVehiculesFinLocation();

        assertEquals(StatutReservation.TERMINEE, reservation.getStatut());
        assertEquals(StatutVehicule.DISPONIBLE, vehicule.getStatut());
        verify(reservationRepository).save(reservation);
        verify(vehiculeRepository).save(vehicule);
    }

    @Test
    void testLibererVehiculesNeChangePasVehiculeEnMaintenance() {
        LocalDate aujourdHui = LocalDate.now(ZoneId.of(ZONE));

        Vehicule vehicule = new Vehicule();
        vehicule.setIdVehicule(3L);
        vehicule.setImmatriculation("TUN-9012");
        vehicule.setStatut(StatutVehicule.MAINTENANCE);

        Reservation reservation = new Reservation();
        reservation.setIdReservation(2L);
        reservation.setDateDebut(aujourdHui.minusDays(4));
        reservation.setDateFin(aujourdHui.minusDays(1));
        reservation.setStatut(StatutReservation.CONFIRMEE);
        reservation.setVehicule(vehicule);

        when(reservationRepository.findByStatutAndDateFinBefore(StatutReservation.CONFIRMEE, aujourdHui))
                .thenReturn(List.of(reservation));
        when(reservationRepository.existsByVehicule_IdVehiculeAndStatut(3L, StatutReservation.CONFIRMEE))
                .thenReturn(false);

        vehiculeSchedulerService.libererVehiculesFinLocation();

        assertEquals(StatutReservation.TERMINEE, reservation.getStatut());
        assertEquals(StatutVehicule.MAINTENANCE, vehicule.getStatut());
        verify(reservationRepository).save(reservation);
        verify(vehiculeRepository, never()).save(any());
    }
}
