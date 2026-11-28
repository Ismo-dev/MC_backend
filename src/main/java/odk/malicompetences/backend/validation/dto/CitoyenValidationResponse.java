package odk.malicompetences.backend.validation.dto;

import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;

import java.time.LocalDateTime;
import java.util.UUID;

public record CitoyenValidationResponse(
        UUID id,
        TypeValidation type,
        StatutValidation statut,
        UUID citoyenCompetenceId,
        String competenceNom,
        UUID preuveId,
        String validateurLabel,
        LocalDateTime dateDemande,
        LocalDateTime dateDecision,
        String commentaire,
        odk.malicompetences.backend.competence.entity.NiveauCompetence niveauValide,
        UUID decisionCorrigeeId
) {
}
