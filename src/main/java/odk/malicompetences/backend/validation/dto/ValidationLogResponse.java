package odk.malicompetences.backend.validation.dto;

import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.validation.entity.ActionJournal;

import java.time.LocalDateTime;
import java.util.UUID;

/** Entrée du journal de validation (auteur null = système). */
public record ValidationLogResponse(UUID id, UUID citoyenCompetenceId, UUID validationId, ActionJournal action,
                                    String methode, EtatCompetence etatAvant, EtatCompetence etatApres,
                                    UUID auteurId, String motif, LocalDateTime date) {
}
