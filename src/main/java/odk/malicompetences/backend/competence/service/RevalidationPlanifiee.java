package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import odk.malicompetences.backend.validation.entity.ActionJournal;
import odk.malicompetences.backend.validation.service.JournalValidationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Passe chaque jour en A_REVALIDER les compétences VALIDEE dont la date de fin de validité est dépassée
 * (cahier des charges v2.0, §4.2). Heure réglable par {@code app.competences.revalidation-cron}.
 */
@Service
public class RevalidationPlanifiee {

    private static final Logger log = LoggerFactory.getLogger(RevalidationPlanifiee.class);

    private final CitoyenCompetenceRepository repository;
    private final JournalValidationService journal;
    private final Clock horloge;

    @Autowired
    public RevalidationPlanifiee(CitoyenCompetenceRepository repository, JournalValidationService journal) {
        this(repository, journal, Clock.systemDefaultZone());
    }

    RevalidationPlanifiee(CitoyenCompetenceRepository repository, JournalValidationService journal, Clock horloge) {
        this.repository = repository;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Scheduled(cron = "${app.competences.revalidation-cron:0 30 2 * * *}")
    @Transactional
    public int marquerEcheancesDepassees() {
        LocalDate aujourdHui = LocalDate.now(horloge);
        int nombre = 0;
        for (CitoyenCompetence cc : repository.findByEtatAndValideJusquauBefore(EtatCompetence.VALIDEE, aujourdHui)) {
            if (CycleCompetence.echeanceDepassee(cc, aujourdHui)) {
                repository.save(cc);
                journal.tracerSysteme(cc, EtatCompetence.VALIDEE, ActionJournal.ECHEANCE, null,
                        "Validité échue le " + cc.getValideJusquau());
                nombre++;
            }
        }
        if (nombre > 0) {
            log.info("{} compétence(s) passée(s) en A_REVALIDER (validité échue).", nombre);
        }
        return nombre;
    }
}
