package odk.malicompetences.backend.competence.dto;

import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import odk.malicompetences.backend.competence.entity.ParcoursCompetence;

import java.util.UUID;

public record CitoyenCompetenceRequest(
        UUID competenceId,
        NiveauCompetence niveau,
        /** FORMEL ou INFORMEL ; facultatif pour rester compatible avec les anciens clients. */
        ParcoursCompetence parcours,
        /** Pratique actuelle (§4.2) : exerce-t-il cette compétence aujourd'hui ? Facultatif. */
        Boolean pratiqueActuelle
) {
    public CitoyenCompetenceRequest(UUID competenceId, NiveauCompetence niveau, ParcoursCompetence parcours) {
        this(competenceId, niveau, parcours, null);
    }

}
