package odk.malicompetences.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import odk.malicompetences.backend.citoyen.entity.Sexe;

import java.util.UUID;

/** {@code consentementRecueilli} : ancien champ, accepté mais ignoré (le consentement est prouvé par le code). */
public record InscriptionAssisteeRequest(
        @NotBlank(message = "Le téléphone est obligatoire") @Size(max = 30) String telephone,
        @Size(max = 255) String email,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 100) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 100) String prenom,
        Sexe sexe,
        UUID communeId,
        Boolean consentementRecueilli
) {
}
