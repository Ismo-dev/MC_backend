package odk.malicompetences.backend.validation.entity;

/** Événement tracé dans le journal de validation (cahier des charges v2.0, §4.3). */
public enum ActionJournal {
    /** Compétence déclarée par le citoyen. */
    DECLARATION,
    /** Preuve déposée (diplôme, attestation, réalisation…). */
    PREUVE_DEPOSEE,
    /** Évaluation demandée (centre, portfolio, maître artisan…). */
    EVALUATION_DEMANDEE,
    /** QCM réussi : badge « Compétence Testée » attribué automatiquement. */
    TEST_REUSSI,
    /** Décision favorable. */
    VALIDATION,
    /** Décision défavorable. */
    REJET,
    /** Contestation acceptée : nouvelle décision qui corrige la précédente. */
    CORRECTION,
    /** Validité échue : compétence à revalider. */
    ECHEANCE,
    /** Import par cohorte certifiée (lot 7). */
    COHORTE
}
