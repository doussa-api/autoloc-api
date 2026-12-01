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
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.repository.IContratRepository;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContratEcheanceSchedulerService {

    private final IContratRepository contratRepository;

    @Value("${app.scheduler.zone}")
    private String zone;

    // Du lundi au vendredi à 7h00
    @Scheduled(cron = "${app.scheduler.contrats.cron}", zone = "${app.scheduler.zone}")
    @Transactional(readOnly = true)
    public void identifierContratsProchesEcheance() {
        LocalDate aujourdHui = LocalDate.now(ZoneId.of(zone));
        LocalDate limite = aujourdHui.plusDays(2); // 48 heures

        List<Contrat> contrats = contratRepository.findByReservation_DateFinBetween(aujourdHui, limite);

        if (contrats.isEmpty()) {
            log.info("Aucun contrat n'arrive à échéance d'ici le {}.", limite);
            return;
        }

        log.info("{} contrat(s) arrivent à échéance sous 48h :", contrats.size());
        contrats.forEach(c ->
                log.info("Contrat #{} - échéance le {}",
                        c.getIdContrat(),
                        c.getReservation().getDateFin()));

        // Ici : envoi d'un email / notification au client si nécessaire
    }
}