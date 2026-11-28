package odk.malicompetences.backend.validation.service;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.validation.dto.ValidationLogResponse;
import odk.malicompetences.backend.validation.mapper.ValidationLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Lecture du journal de validation d'une compétence : le citoyen propriétaire, un évaluateur ou l'administration. */
@Service
@Transactional(readOnly = true)
public class ConsultationJournalService {

    private final JournalValidationService journal;
    private final CitoyenCompetenceRepository competences;
    private final ValidationLogMapper mapper;

    public ConsultationJournalService(JournalValidationService journal, CitoyenCompetenceRepository competences,
                                      ValidationLogMapper mapper) {
        this.journal = journal;
        this.competences = competences;
        this.mapper = mapper;
    }

    public List<ValidationLogResponse> journal(UUID citoyenCompetenceId) {
        CitoyenCompetence cc = competences.findById(citoyenCompetenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Compétence du citoyen introuvable"));
        if (!Acces.aLaPermission(CodePermission.SKILL_EVALUATE)) {
            Acces.exigerProprietaire(cc.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        }
        return journal.historique(citoyenCompetenceId).stream().map(mapper::entree).toList();
    }
}
