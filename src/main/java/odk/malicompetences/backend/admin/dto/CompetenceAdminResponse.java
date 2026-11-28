package odk.malicompetences.backend.admin.dto;

import java.util.UUID;

public record CompetenceAdminResponse(
        UUID id, String nom, String description, String metierNom, String secteurNom
) {}
