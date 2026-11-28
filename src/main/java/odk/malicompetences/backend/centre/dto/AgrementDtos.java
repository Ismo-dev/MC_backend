package odk.malicompetences.backend.centre.dto;

import jakarta.validation.constraints.NotNull;
import odk.malicompetences.backend.centre.entity.StatutCentre;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Agrément des centres et habilitations des évaluateurs. */
public final class AgrementDtos {

    private AgrementDtos() {
    }

    public record CompetenceRef(UUID id, String nom) {}

    public record AgrementResponse(UUID centreId, String centreNom, StatutCentre statut, List<CompetenceRef> competences) {}

    public record AgrementRequest(@NotNull StatutCentre statut, @NotNull List<UUID> competenceIds) {}

    public record HabilitationResponse(UUID centreId, UUID citoyenId, boolean actif, LocalDate dateFin,
                                       boolean toutesCompetencesAgreees, List<CompetenceRef> competences) {}

    public record HabilitationRequest(List<UUID> competenceIds, LocalDate dateFin) {}
}
