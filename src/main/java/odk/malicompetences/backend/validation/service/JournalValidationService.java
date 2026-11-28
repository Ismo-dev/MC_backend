package odk.malicompetences.backend.validation.service;

import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.validation.entity.ActionJournal;
import odk.malicompetences.backend.validation.entity.ValidationLog;
import odk.malicompetences.backend.validation.repository.ValidationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Écrit le journal de validation (cahier des charges v2.0, §4.3). Appelé dans la même transaction que le
 * changement d'état : si l'opération échoue, l'entrée disparaît avec elle ; si elle réussit, la trace existe.
 */
@Service
public class JournalValidationService {

    private final ValidationLogRepository repository;

    public JournalValidationService(ValidationLogRepository repository) {
        this.repository = repository;
    }

    /**
     * Trace un événement sur une compétence. {@code etatAvant} est l'état lu avant l'opération ;
     * l'état après est celui de la compétence au moment de l'appel. L'auteur est le compte connecté.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public ValidationLog tracer(CitoyenCompetence cc, EtatCompetence etatAvant, ActionJournal action,
                                String methode, String motif, UUID validationId) {
        return tracer(cc, etatAvant, action, methode, motif, validationId, Acces.utilisateurId().orElse(null));
    }

    /** Événement du système (correction automatique d'un QCM, échéance) : aucun auteur humain. */
    @Transactional(propagation = Propagation.MANDATORY)
    public ValidationLog tracerSysteme(CitoyenCompetence cc, EtatCompetence etatAvant, ActionJournal action,
                                       String methode, String motif) {
        return tracer(cc, etatAvant, action, methode, motif, null, null);
    }

    private ValidationLog tracer(CitoyenCompetence cc, EtatCompetence etatAvant, ActionJournal action,
                                 String methode, String motif, UUID validationId, UUID auteurId) {
        return repository.save(ValidationLog.nouvelle(cc.getId(), validationId, action, methode, etatAvant,
                cc.getEtat(), auteurId, motif, LocalDateTime.now()));
    }

    @Transactional(readOnly = true)
    public List<ValidationLog> historique(UUID citoyenCompetenceId) {
        return repository.findByCitoyenCompetenceIdOrderByCreeLeAsc(citoyenCompetenceId);
    }
}
