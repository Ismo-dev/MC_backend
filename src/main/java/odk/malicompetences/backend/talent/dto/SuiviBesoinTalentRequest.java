package odk.malicompetences.backend.talent.dto;

import odk.malicompetences.backend.talent.entity.StatutSuiviBesoinTalent;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record SuiviBesoinTalentRequest(
        @NotNull(message = "L'ID de l'organisation est obligatoire")
        UUID organisationId,

        @NotNull(message = "L'ID du besoin est obligatoire")
        UUID besoinId,

        @NotNull(message = "L'ID du citoyen (talent) est obligatoire")
        UUID citoyenId,

        @NotNull(message = "Le statut du suivi est obligatoire")
        StatutSuiviBesoinTalent statut,

        /** Ignoré : le score est calculé par le serveur (v2.0 §4.5). Conservé pour la compatibilité des clients. */
        BigDecimal scoreCorrespondance,
        /** Ignoré, comme le score. */
        String detailsCorrespondance,
        String noteInterne
) {}