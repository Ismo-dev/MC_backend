package odk.malicompetences.backend.territoire.mapper;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import odk.malicompetences.backend.territoire.dto.QuartierVillageDtos.*;
import odk.malicompetences.backend.territoire.entity.QuartierVillage;
import odk.malicompetences.backend.territoire.entity.StatutLocalite;
import odk.malicompetences.backend.territoire.entity.TypeLocalite;

/** Conversions entités → DTO. */
public final class QuartierVillageMapper {

    private QuartierVillageMapper() {
    }

    public static QuartierVillageResponse quartierVillageResponse(QuartierVillage q) {
        return new QuartierVillageResponse(q.getId(), q.getCommune().getId(), q.getCommune().getNom(), q.getNom(),
                q.getType(), q.getStatut());
    }
}
