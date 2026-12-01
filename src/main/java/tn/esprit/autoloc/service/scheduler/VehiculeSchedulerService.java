package tn.esprit.autoloc.service.scheduler;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

@Service
@Slf4j
@RequiredArgsConstructor
public class VehiculeSchedulerService {

    private final IReservationRepository reservationRepository;
    private final IVehiculeRepository vehiculeRepository;

    @Value("${app.scheduler.zone}")
    private String zone;

    // Tous les jours à 1h00
    @Scheduled(cron = "${app.scheduler.vehicules.cron}", zone = "${app.scheduler.zone}")
    @Transactional
    public void libererVehiculesFinLocation() {
        LocalDate aujourdHui = LocalDate.now(ZoneId.of(zone));

        List<Reservation> aTerminer = reservationRepository
                .findByStatutAndDateFinBefore(StatutReservation.CONFIRMEE, aujourdHui);

        for (Reservation reservation : aTerminer) {
            // 1. Fermer le statut de la location
            reservation.setStatut(StatutReservation.TERMINEE);
            reservationRepository.save(reservation);

            // 2. Remettre le véhicule à DISPONIBLE (s'il n'a pas d'autre location confirmée en cours)
            Vehicule vehicule = reservation.getVehicule();
            if (vehicule != null) {
                boolean autreLocation = reservationRepository
                        .existsByVehicule_IdVehiculeAndStatut(
                                vehicule.getIdVehicule(), StatutReservation.CONFIRMEE);

                // Ne pas écraser un véhicule en MAINTENANCE
                if (!autreLocation && vehicule.getStatut() != StatutVehicule.MAINTENANCE) {
                    vehicule.setStatut(StatutVehicule.DISPONIBLE);
                    vehiculeRepository.save(vehicule);
                }
            }
        }

        log.info("{} location(s) clôturée(s) (StatutReservation.TERMINEE).", aTerminer.size());
    }
}