package odk.malicompetences.backend.admin.dto;

import java.util.UUID;

public record PropositionAdminResponse(UUID id, String libelle, boolean estCorrecte) {}
