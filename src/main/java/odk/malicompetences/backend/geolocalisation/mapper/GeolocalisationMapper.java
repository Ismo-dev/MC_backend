package odk.malicompetences.backend.geolocalisation.mapper;

import java.time.LocalDateTime;
import odk.malicompetences.backend.geolocalisation.dto.PositionResponse;

/** Conversions entités → DTO. */
public final class GeolocalisationMapper {

    private GeolocalisationMapper() {
    }

    public static PositionResponse positionResponse(Double latitude, Double longitude, LocalDateTime date) {
        return new PositionResponse(latitude, longitude, date, latitude != null && longitude != null);
    }
}
