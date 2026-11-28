package odk.malicompetences.backend.besoin.dto;

import odk.malicompetences.backend.besoin.entity.StatutBesoin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BesoinRequest(
        @NotNull(message = "L'ID de l'organisation est obligatoire")
        UUID organisationId,

        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 200, message = "Le titre ne doit pas dépasser 200 caractères")
        String titre,

        String description,

        @NotNull(message = "Le statut du besoin est obligatoire")
        StatutBesoin statut,

        LocalDate dateDebut,

        LocalDate dateFin,

        List<BesoinCompetenceRequest> competences,

        /** Zone : territoire (région, district ou cercle) et/ou commune ; vide = national. */
        UUID regionId,
        UUID communeId
) {
    public BesoinRequest(UUID organisationId, String titre, String description, StatutBesoin statut,
                         LocalDate dateDebut, LocalDate dateFin, List<BesoinCompetenceRequest> competences) {
        this(organisationId, titre, description, statut, dateDebut, dateFin, competences, null, null);
    }
}