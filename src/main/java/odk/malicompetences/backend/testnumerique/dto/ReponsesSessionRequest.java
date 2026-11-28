package odk.malicompetences.backend.testnumerique.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Réponses du candidat : pour chaque question tirée, les propositions cochées. */
public record ReponsesSessionRequest(@NotNull Map<UUID, List<UUID>> reponses) {
}
