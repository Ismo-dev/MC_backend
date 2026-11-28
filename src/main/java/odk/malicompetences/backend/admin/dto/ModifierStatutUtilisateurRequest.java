package odk.malicompetences.backend.admin.dto;

import jakarta.validation.constraints.NotNull;

public record ModifierStatutUtilisateurRequest(@NotNull Boolean actif) {}
