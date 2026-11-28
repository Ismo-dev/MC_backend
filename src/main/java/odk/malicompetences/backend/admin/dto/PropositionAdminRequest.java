package odk.malicompetences.backend.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record PropositionAdminRequest(@NotBlank String texte, boolean correcte) {}
