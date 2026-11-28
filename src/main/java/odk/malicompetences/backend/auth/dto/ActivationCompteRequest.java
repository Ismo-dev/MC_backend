package odk.malicompetences.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Activation d'un compte créé pour le citoyen (cohorte) : numéro, code reçu, mot de passe choisi. */
public record ActivationCompteRequest(
        @NotBlank(message = "Le numéro de téléphone est obligatoire") String identifiant,
        @NotBlank(message = "Le code est obligatoire") String code,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, max = 100, message = "Le mot de passe doit contenir entre 8 et 100 caractères") String motDePasse
) {
}
