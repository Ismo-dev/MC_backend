package odk.malicompetences.backend.talent.dto;

import java.util.List;
import java.util.UUID;

public record TalentMatchingResponse(
        UUID talentId,
        TalentRechercheResponse talent,
        int score,
        int points,
        String statut,
        List<String> competencesCorrespondantes,
        List<String> competencesManquantes,
        String explication,
        /** Détail du score (cahier des charges v2.0, §4.5) : chaque critère sur 100, pondéré 40/30/20/10. */
        int scoreCompetences,
        int scoreVerification,
        int scoreProximite,
        int scoreExperience
) {
}
