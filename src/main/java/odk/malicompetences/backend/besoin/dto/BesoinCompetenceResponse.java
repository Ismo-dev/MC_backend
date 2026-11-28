package odk.malicompetences.backend.besoin.dto;

import odk.malicompetences.backend.competence.entity.NiveauCompetence;

import java.util.UUID;

public record BesoinCompetenceResponse(
        UUID id,
        UUID competenceId,
        String competenceNom,
        NiveauCompetence niveauMinimum,
        Integer quantite
) {}