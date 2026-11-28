package odk.malicompetences.backend.validation.mapper;

import java.time.LocalDateTime;
import java.util.UUID;
import odk.malicompetences.backend.validation.dto.CitoyenValidationResponse;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;

import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.Validation;
import odk.malicompetences.backend.validation.dto.ValidationRequest;
import odk.malicompetences.backend.validation.dto.ValidationResponse;

import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

@Component
public class ValidationMapper {

    public Validation toEntity(ValidationRequest request, CitoyenCompetence citoyenCompetence, Preuve preuve, Utilisateur valideePar, Centre centre) {
        if (request == null) return null;

        Validation validation = new Validation();
        validation.setCitoyenCompetence(citoyenCompetence);
        validation.setPreuve(preuve);
        validation.setValideePar(valideePar);
        validation.setCentre(centre);
        validation.setType(request.type());
        // Une nouvelle validation reste en attente jusqu'à la décision d'un évaluateur autorisé.
        validation.setStatut(StatutValidation.EN_ATTENTE);
        validation.setCommentaire(request.commentaire());
        validation.setDateExpiration(request.dateExpiration());

        return validation;
    }

    public void updateEntity(ValidationRequest request, Validation validation, CitoyenCompetence citoyenCompetence, Preuve preuve, Centre centre) {
        if (request != null && validation != null) {
            if (citoyenCompetence != null) {
                validation.setCitoyenCompetence(citoyenCompetence);
            }
            validation.setPreuve(preuve); // Peut être null
            validation.setCentre(centre); // Peut être null
            validation.setType(request.type());
            validation.setCommentaire(request.commentaire());
            validation.setDateExpiration(request.dateExpiration());

        }
    }

    public ValidationResponse toResponse(Validation validation) {
        if (validation == null) return null;

        UUID citoyenCompetenceId = validation.getCitoyenCompetence() != null ? validation.getCitoyenCompetence().getId() : null;
        UUID preuveId = validation.getPreuve() != null ? validation.getPreuve().getId() : null;
        UUID valideeParId = validation.getValideePar() != null ? validation.getValideePar().getId() : null;
        String valideeParTelephone = validation.getValideePar() != null ? validation.getValideePar().getTelephone() : null;
        UUID centreId = validation.getCentre() != null ? validation.getCentre().getId() : null;
        String centreNom = validation.getCentre() != null ? validation.getCentre().getNom() : null;

        return new ValidationResponse(
                validation.getId(),
                citoyenCompetenceId,
                preuveId,
                valideeParId,
                valideeParTelephone,
                centreId,
                centreNom,
                validation.getType(),
                validation.getStatut(),
                validation.getDateValidation(),
                validation.getCommentaire(),
                validation.getDateExpiration(),
                validation.getNiveauValide(),
                validation.getDecisionCorrigee() == null ? null : validation.getDecisionCorrigee().getId()
        );
    }

    public static CitoyenValidationResponse citoyenValidationResponse(Validation validation) {
        String validateurLabel = validation.getCentre() == null
                ? (validation.getDateValidation() == null ? null : "Évaluateur")
                : validation.getCentre().getNom();
        return new CitoyenValidationResponse(
                validation.getId(),
                validation.getType(),
                validation.getStatut(),
                validation.getCitoyenCompetence().getId(),
                validation.getCitoyenCompetence().getCompetence().getNom(),
                validation.getPreuve() == null ? null : validation.getPreuve().getId(),
                validateurLabel,
                validation.getDateDemande(),
                validation.getDateValidation(),
                validation.getCommentaire(),
                validation.getNiveauValide(),
                validation.getDecisionCorrigee() == null ? null : validation.getDecisionCorrigee().getId()
        );
    }
}
