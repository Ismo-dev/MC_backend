package odk.malicompetences.backend.admin.dto;

import odk.malicompetences.backend.validation.entity.StatutValidation;

public record ModifierStatutValidationRequest(StatutValidation statut, String commentaire) {}
