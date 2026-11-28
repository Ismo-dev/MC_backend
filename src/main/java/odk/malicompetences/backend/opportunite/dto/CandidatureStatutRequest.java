package odk.malicompetences.backend.opportunite.dto;

import odk.malicompetences.backend.opportunite.entity.StatutCandidature;

import jakarta.validation.constraints.NotNull;

public record CandidatureStatutRequest(@NotNull StatutCandidature statut) {
}
