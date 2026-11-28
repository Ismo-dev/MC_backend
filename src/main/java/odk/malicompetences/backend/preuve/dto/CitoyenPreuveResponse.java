package odk.malicompetences.backend.preuve.dto;

import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.entity.TypePreuve;

import odk.malicompetences.backend.validation.entity.StatutValidation;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.UUID;

public record CitoyenPreuveResponse(
        UUID id,
        TypePreuve type,
        UUID citoyenCompetenceId,
        String competenceNom,
        LocalDateTime date,
        String fichierNom,
        String fichierUrl,
        StatutValidation statut
) {
}
