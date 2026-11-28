package odk.malicompetences.backend.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.List;
import java.util.UUID;

public record TestAdminRequest(
        UUID competenceId,
        String titre,
        String description,
        Boolean actif,
        List<@Valid QuestionAdminRequest> questions,
        /** Durée du QCM chronométré (1 à 180 minutes ; 15 par défaut). */
        @Min(1) @Max(180) Integer dureeMinutes,
        /** Nombre de questions tirées au hasard dans la banque (null = toutes). */
        @Min(1) Integer nombreQuestions
) {}
