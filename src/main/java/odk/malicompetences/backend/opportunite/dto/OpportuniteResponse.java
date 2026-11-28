package odk.malicompetences.backend.opportunite.dto;

import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;
import odk.malicompetences.backend.opportunite.entity.TypeOpportunite;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record OpportuniteResponse(
        UUID id,
        UUID categorieId,
        String categorieNom,
        String titre,
        String description,
        StatutOpportunite statut,
        TypeOpportunite type,
        LocalDateTime datePublication,
        LocalDate dateExpiration,
        UUID regionId,
        String regionNom,
        UUID communeId,
        String communeNom,
        /** « Bamako · Commune IV », « Région de Ségou » ou « Tout le Mali ». */
        String localite,
        long nombreCandidatures,
        /** Secteur visé ; null = tous les secteurs. */
        UUID secteurId,
        String secteurNom
) {}
