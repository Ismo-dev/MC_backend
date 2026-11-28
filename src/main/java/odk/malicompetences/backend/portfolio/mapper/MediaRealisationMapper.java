package odk.malicompetences.backend.portfolio.mapper;

import odk.malicompetences.backend.portfolio.entity.MediaRealisation;
import odk.malicompetences.backend.portfolio.dto.MediaRealisationResponse;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MediaRealisationMapper {

    public MediaRealisationResponse toResponse(
            MediaRealisation media, UUID portfolioId
    ) {
        return new MediaRealisationResponse(
                media.getId(),
                media.getType(),
                media.getUrl(),
                media.getNomFichier(),
                portfolioId
        );
    }
}