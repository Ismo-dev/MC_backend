package odk.malicompetences.backend.admin.dto;

import java.util.UUID;

public record ValidationAdminResponse(UUID id, String type, String libelle, String statut) {}
