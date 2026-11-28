package odk.malicompetences.backend.talent.dto;

import odk.malicompetences.backend.competence.entity.NiveauCompetence;

import java.util.UUID;

/**
 * Critères de recherche de talents. Les champs texte (competence, metier, localisation) cherchent par nom ;
 * les champs UUID (competenceId, metierId, regionId, communeId) cherchent par identifiant (utilisés par le mobile).
 */
public record TalentFiltres(
        String competence,
        String metier,
        String localisation,
        String disponibilite,
        String q,
        UUID competenceId,
        UUID metierId,
        UUID regionId,
        UUID communeId,
        NiveauCompetence niveauMin,
        /** Nœud DOME de n'importe quel niveau (1 à 5) : talents ayant une compétence sous ce nœud. */
        UUID domeId,
        /** true : compétence VALIDEE ou TESTEE seulement. */
        Boolean verifie,
        /** État exact de la compétence recherchée. */
        odk.malicompetences.backend.competence.entity.EtatCompetence etat,
        UUID quartierId,
        /** true : diaspora seulement ; false : résidents du Mali. */
        Boolean diaspora
) {
    public TalentFiltres(String competence, String metier, String localisation, String disponibilite, String q,
                         UUID competenceId, UUID metierId, UUID regionId, UUID communeId, NiveauCompetence niveauMin) {
        this(competence, metier, localisation, disponibilite, q, competenceId, metierId, regionId, communeId, niveauMin,
                null, null, null, null, null);
    }

}
