package odk.malicompetences.backend.territoire.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import odk.malicompetences.backend.territoire.entity.QuartierVillage;
import odk.malicompetences.backend.territoire.entity.StatutLocalite;
import odk.malicompetences.backend.territoire.entity.TypeLocalite;

import java.util.UUID;

public final class QuartierVillageDtos {

    private QuartierVillageDtos() {
    }

    public record QuartierVillageRequest(
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 150) String nom,
            @NotNull(message = "Indiquez s'il s'agit d'un quartier ou d'un village") TypeLocalite type) {
    }

    /** Décision de l'administration sur une proposition (et correction éventuelle du nom). */
    public record DecisionQuartierRequest(@NotNull StatutLocalite statut, @Size(max = 150) String nom) {
    }

    public record QuartierVillageResponse(UUID id, UUID communeId, String communeNom, String nom, TypeLocalite type,
                                          StatutLocalite statut) {
    }
}
