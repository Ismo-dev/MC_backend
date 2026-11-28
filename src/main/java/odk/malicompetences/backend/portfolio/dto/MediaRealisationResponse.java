package odk.malicompetences.backend.portfolio.dto;

import odk.malicompetences.backend.portfolio.entity.TypeMedia;

import java.util.UUID;

public record MediaRealisationResponse(
        UUID id,
        TypeMedia type,
        String urlMedia,
        String legende,
        UUID portfolioId
) {}