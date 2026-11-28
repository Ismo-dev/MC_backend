package odk.malicompetences.backend.contestation.entity;

public enum TypeObjetContestation {
    /** Une décision de validation (obligatoirement référencée). */
    DECISION_VALIDATION,
    /** Une donnée du profil (champ_concerne précise laquelle). */
    DONNEE_PROFIL,
    AUTRE
}
