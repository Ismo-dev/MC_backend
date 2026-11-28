package odk.malicompetences.backend.geolocalisation.dto;

import java.time.LocalDateTime;

public record PositionResponse(Double latitude, Double longitude, LocalDateTime datePosition, boolean definie) {

}
