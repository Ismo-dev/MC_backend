package odk.malicompetences.backend.competence.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import odk.malicompetences.backend.competence.entity.ParcoursCompetence;

import java.util.List;
import java.util.UUID;

/** Écrans hérités secteur / métier / compétence de l'administration (traduits dans le DOME, décision D1). */
public final class ReferentielAdminDtos {

    private ReferentielAdminDtos() {
    }

    public record SecteurRequest(@NotBlank @Size(max = 150) String nom, String description) {}

    public record SecteurResponse(UUID id, String nom, String description) {}

    public record MetierRequest(@NotNull UUID secteurId, @NotBlank @Size(max = 150) String nom, String description) {}

    public record MetierResponse(UUID id, UUID secteurId, String secteurNom, String nom, String description) {}

    public record CompetenceAdminRequest(@NotNull UUID metierId, @NotBlank @Size(max = 200) String nom, String description,
                                         /** Parcours possibles ; vide = formel et informel. */
                                         List<ParcoursCompetence> parcoursPossibles) {}

    public record CompetenceAdminResponse(UUID id, UUID metierId, String metierNom, UUID secteurId,
                                          String secteurNom, String nom, String description,
                                          List<ParcoursCompetence> parcoursPossibles) {}
}
