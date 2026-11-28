package odk.malicompetences.backend.testnumerique.dto;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ResultatTestResponse(UUID id, UUID testId, UUID citoyenId,
                                   BigDecimal score, boolean reussi,
                                   LocalDateTime datePassage, UUID preuveId) {
}
