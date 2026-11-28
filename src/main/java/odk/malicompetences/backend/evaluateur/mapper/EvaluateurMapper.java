package odk.malicompetences.backend.evaluateur.mapper;

import java.time.LocalDateTime;
import java.util.UUID;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurCentreResponse;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurDemandeResponse;
import odk.malicompetences.backend.evaluateur.entity.EvaluateurCentre;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;

/** Conversions entités → DTO. */
public final class EvaluateurMapper {

    private EvaluateurMapper() {
    }

    public static EvaluateurCentreResponse evaluateurCentreResponse(EvaluateurCentre e){return new EvaluateurCentreResponse(e.getId(),e.getCitoyen().getId(),e.getCitoyen().getNom(),e.getCitoyen().getPrenom(),e.getCentre().getId(),e.getCentre().getNom(),e.getSpecialite(),e.isActif(),e.getDateDesignation());}

    public static EvaluateurDemandeResponse evaluateurDemandeResponse(Validation v) {
        var cc = v.getCitoyenCompetence();
        var citoyen = cc.getCitoyen();
        var competence = cc.getCompetence();
        var preuve = v.getPreuve();
        return new EvaluateurDemandeResponse(
                v.getId(), v.getCentre() == null ? null : v.getCentre().getId(),
                v.getCentre() == null ? null : v.getCentre().getNom(),
                citoyen.getId(), citoyen.getNom(), citoyen.getPrenom(),
                cc.getId(), competence == null ? null : competence.getNom(),
                cc.getNiveau() == null ? null : cc.getNiveau().name(),
                cc.getEtat() == null ? null : cc.getEtat().name(),
                preuve == null ? null : preuve.getId(), preuve == null ? null : preuve.getTitre(),
                preuve == null || preuve.getType() == null ? null : preuve.getType().name(),
                preuve == null ? null : preuve.getDescription(), preuve == null ? null : preuve.getFichierUrl(),
                v.getType(), v.getStatut(), v.getDateDemande(), v.getCommentaire()
        );
    }
}
