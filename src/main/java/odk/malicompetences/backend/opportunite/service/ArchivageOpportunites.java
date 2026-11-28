package odk.malicompetences.backend.opportunite.service;

import odk.malicompetences.backend.opportunite.entity.Opportunite;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;
import odk.malicompetences.backend.opportunite.repository.OpportuniteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Archivage automatique à expiration (cahier des charges v2.0, §4.6) : chaque nuit, les annonces publiées dont la
 * date d'expiration est passée deviennent ARCHIVEE. Heure réglable par {@code app.opportunites.archivage-cron}.
 */
@Service
public class ArchivageOpportunites {

    private static final Logger log = LoggerFactory.getLogger(ArchivageOpportunites.class);

    private final OpportuniteRepository repository;
    private final Clock horloge;

    @Autowired
    public ArchivageOpportunites(OpportuniteRepository repository) {
        this(repository, Clock.systemDefaultZone());
    }

    ArchivageOpportunites(OpportuniteRepository repository, Clock horloge) {
        this.repository = repository;
        this.horloge = horloge;
    }

    @Scheduled(cron = "${app.opportunites.archivage-cron:0 15 1 * * *}")
    @Transactional
    public int archiverExpirees() {
        LocalDate aujourdHui = LocalDate.now(horloge);
        int nombre = 0;
        for (Opportunite op : repository.findByStatutAndDateExpirationBefore(StatutOpportunite.PUBLIEE, aujourdHui)) {
            op.setStatut(StatutOpportunite.ARCHIVEE);
            repository.save(op);
            nombre++;
        }
        if (nombre > 0) {
            log.info("{} opportunité(s) archivée(s) automatiquement (date d'expiration passée).", nombre);
        }
        return nombre;
    }
}
