package odk.malicompetences.backend.competence.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * États stricts d'une compétence déclarée (cahier des charges v2.0, §4.2) :
 * {@code NON_VERIFIEE → EN_COURS → TESTEE (via QCM) ou VALIDEE (via preuve/cohorte/évaluateur) → REJETEE ou A_REVALIDER}.
 * Les seules transitions possibles sont celles de {@link #suivantsAutorises()} ; elles sont appliquées par
 * {@link odk.malicompetences.backend.competence.service.CycleCompetence}.
 */
public enum EtatCompetence {

    /** Déclarée par le citoyen, aucune vérification engagée. */
    NON_VERIFIEE,
    /** Vérification engagée : preuve déposée ou évaluation demandée. */
    EN_COURS,
    /** Badge « Compétence Testée » : QCM réussi, sans intervention humaine. */
    TESTEE,
    /** Validée par une preuve, une cohorte certifiée ou un évaluateur habilité. */
    VALIDEE,
    /** Vérification défavorable ; une nouvelle tentative est possible. */
    REJETEE,
    /** Validation arrivée à échéance : à faire revalider. */
    A_REVALIDER;

    public Set<EtatCompetence> suivantsAutorises() {
        return switch (this) {
            case NON_VERIFIEE -> EnumSet.of(EN_COURS);
            case EN_COURS -> EnumSet.of(TESTEE, VALIDEE, REJETEE);
            // Après le QCM, une évaluation peut être demandée (EN_COURS) ou une décision rendue.
            case TESTEE -> EnumSet.of(EN_COURS, VALIDEE, REJETEE, A_REVALIDER);
            case VALIDEE -> EnumSet.of(REJETEE, A_REVALIDER);
            // Nouvelle tentative ; une contestation acceptée peut aussi rétablir une validation.
            case REJETEE -> EnumSet.of(EN_COURS, VALIDEE);
            case A_REVALIDER -> EnumSet.of(EN_COURS);
        };
    }

    public boolean peutPasserA(EtatCompetence cible) {
        return suivantsAutorises().contains(cible);
    }
}
