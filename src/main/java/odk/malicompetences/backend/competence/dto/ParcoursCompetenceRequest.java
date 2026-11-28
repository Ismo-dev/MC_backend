package odk.malicompetences.backend.competence.dto;

import odk.malicompetences.backend.competence.entity.ParcoursCompetence;

import jakarta.validation.constraints.NotNull;

public record ParcoursCompetenceRequest(@NotNull ParcoursCompetence parcours) {
}
