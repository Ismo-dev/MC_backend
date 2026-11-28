package odk.malicompetences.backend.admin.dto;

import odk.malicompetences.backend.centre.entity.StatutCentre;

import java.util.UUID;

public record CentreAdminResponse(
        UUID id, String nom, String description, String adresse, String telephone,
        UUID administrateurId, String administrateurEmail,
        StatutCentre statut, long nombreCompetencesAgreees
) {}
