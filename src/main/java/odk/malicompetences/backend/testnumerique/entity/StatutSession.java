package odk.malicompetences.backend.testnumerique.entity;

/** Issue d'une session de passage d'un QCM chronométré. */
public enum StatutSession {
    /** Questions tirées, chronomètre lancé. */
    EN_COURS,
    /** Réponses remises dans le temps et corrigées. */
    SOUMISE,
    /** Temps écoulé sans remise : compte comme une tentative échouée. */
    EXPIREE,
    /** La banque du test a changé pendant la session : tentative annulée, non comptée. */
    ANNULEE
}
