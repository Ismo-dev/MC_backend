package odk.malicompetences.backend.territoire.entity;

/** Un quartier ou village proposé par un citoyen n'entre au référentiel qu'une fois validé par l'administration. */
public enum StatutLocalite {
    VALIDE,
    PROPOSE,
    REFUSE
}
