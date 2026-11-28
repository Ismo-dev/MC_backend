package odk.malicompetences.backend.evaluateur.dto;

import odk.malicompetences.backend.validation.entity.Validation;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import java.time.LocalDateTime;
import java.util.UUID;

/** Vue limitée aux informations nécessaires à l'évaluation au centre. */
public record EvaluateurDemandeResponse(
        UUID id, UUID centreId, String centreNom,
        UUID citoyenId, String citoyenNom, String citoyenPrenom,
        UUID citoyenCompetenceId, String competenceNom, String niveauCompetence, String etatCompetence,
        UUID preuveId, String preuveTitre, String preuveType, String preuveDescription, String preuveUrl,
        TypeValidation type, StatutValidation statut, LocalDateTime dateDemande,
        String commentaire
) {
}
