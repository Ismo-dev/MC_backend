package odk.malicompetences.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record CodeConsentementRequest(@NotBlank(message = "Le code de consentement est obligatoire") String code) {
}
