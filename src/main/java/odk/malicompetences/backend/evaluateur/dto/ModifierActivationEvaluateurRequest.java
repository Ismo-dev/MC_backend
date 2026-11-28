package odk.malicompetences.backend.evaluateur.dto;

import jakarta.validation.constraints.NotNull;

public record ModifierActivationEvaluateurRequest(@NotNull Boolean actif) {}
