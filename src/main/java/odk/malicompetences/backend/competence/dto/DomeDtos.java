package odk.malicompetences.backend.competence.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.entity.ParcoursCompetence;

import java.util.List;
import java.util.UUID;

/** Échanges du référentiel DOME (cahier des charges v2.0, §2.1). */
public final class DomeDtos {

    private DomeDtos() {
    }

    /** Un nœud, avec son chemin (du niveau 1 jusqu'à lui) pour l'afficher sans autre appel. */
    public record NoeudDome(UUID id, int niveau, String code, String nom, String description, UUID parentId,
                            boolean declarable, List<ParcoursCompetence> parcoursPossibles, List<Etape> chemin) {

    }

    public record Etape(UUID id, int niveau, String nom) {
    }

    public record NoeudDomeRequest(
            UUID parentId,
            @NotNull(message = "Le niveau est obligatoire") @Min(1) @Max(5) Integer niveau,
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 200) String nom,
            @Size(max = 32) String code,
            String description,
            /** Niveaux 4-5 : parcours d'acquisition possibles ; vide = formel et informel. */
            List<ParcoursCompetence> parcoursPossibles
    ) {
    }
}
