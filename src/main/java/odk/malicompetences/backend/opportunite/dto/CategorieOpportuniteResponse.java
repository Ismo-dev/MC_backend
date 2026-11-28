package odk.malicompetences.backend.opportunite.dto;

import java.util.UUID;

public record CategorieOpportuniteResponse(
        UUID id,
        String nom,
        String description
) {}