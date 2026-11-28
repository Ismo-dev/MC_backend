package odk.malicompetences.backend.admin.dto;

import java.util.UUID;

public record CitoyenAdminResponse(UUID id, String nom, String prenom, String disponibilite) {}
