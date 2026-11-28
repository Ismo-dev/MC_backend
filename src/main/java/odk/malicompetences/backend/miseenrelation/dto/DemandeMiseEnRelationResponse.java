package odk.malicompetences.backend.miseenrelation.dto;

import odk.malicompetences.backend.miseenrelation.entity.StatutContact;

import java.time.LocalDateTime;
import java.util.UUID;

public record DemandeMiseEnRelationResponse(
        UUID id,
        UUID demandeurId,
        String demandeurNomComplet,
        UUID destinataireId,
        String destinataireNomComplet,
        UUID suiviBesoinTalentId,
        StatutContact statut,
        String message,
        LocalDateTime dateDemande,
        LocalDateTime dateReponse,
        /** Coordonnées du talent : renseignées seulement une fois la demande acceptée (v2.0 §4.5). */
        String destinataireTelephone,
        String destinataireEmail
) {}