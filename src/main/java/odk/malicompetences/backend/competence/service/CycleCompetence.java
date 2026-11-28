package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

import static odk.malicompetences.backend.competence.entity.EtatCompetence.*;

/**
 * Point unique de changement d'état d'une compétence (cahier des charges v2.0, §4.2). Aucun service ne doit
 * appeler {@code setEtat} directement : chaque événement métier a sa méthode, qui n'applique que des
 * transitions autorisées par {@link EtatCompetence#suivantsAutorises()}. L'appelant enregistre l'entité.
 */
public final class CycleCompetence {

    /** États depuis lesquels un dépôt de preuve engage une vérification. */
    private static final Set<EtatCompetence> RELANCABLES_PAR_PREUVE = EnumSet.of(NON_VERIFIEE, REJETEE, A_REVALIDER);
    /** États depuis lesquels une demande d'évaluation engage une vérification. */
    private static final Set<EtatCompetence> RELANCABLES_PAR_DEMANDE = EnumSet.of(NON_VERIFIEE, REJETEE, A_REVALIDER, TESTEE);

    private CycleCompetence() {
    }

    /** Nouvelle déclaration : toujours NON_VERIFIEE. */
    public static void declarer(CitoyenCompetence cc) {
        cc.setEtat(NON_VERIFIEE);
    }

    /** Preuve déposée : la vérification est engagée (sans effet si déjà en cours, testée ou validée). */
    public static boolean preuveDeposee(CitoyenCompetence cc) {
        return RELANCABLES_PAR_PREUVE.contains(cc.getEtat()) && passer(cc, EN_COURS);
    }

    /** Demande d'évaluation (centre, portfolio, maître artisan…) : la vérification est engagée. */
    public static boolean evaluationDemandee(CitoyenCompetence cc) {
        return RELANCABLES_PAR_DEMANDE.contains(cc.getEtat()) && passer(cc, EN_COURS);
    }

    /**
     * QCM réussi : badge « Compétence Testée » attribué automatiquement. Une compétence déjà VALIDEE ne
     * redescend pas ; une compétence non vérifiée passe par EN_COURS puis TESTEE.
     */
    public static boolean testReussi(CitoyenCompetence cc) {
        if (cc.getEtat() == VALIDEE || cc.getEtat() == TESTEE) {
            return false;
        }
        if (cc.getEtat() != EN_COURS) {
            passer(cc, EN_COURS);
        }
        return passer(cc, TESTEE);
    }

    /** Décision favorable d'un évaluateur, d'un centre ou d'une cohorte certifiée. */
    public static boolean validee(CitoyenCompetence cc) {
        return passer(cc, VALIDEE);
    }

    /**
     * Décision défavorable. La compétence n'est rejetée que si la vérification en cours aboutit
     * ({@code autreDemandeEnAttente} faux) : un QCM réussi ou une validation obtenue par une autre méthode
     * ne sont pas effacés par le rejet d'une demande.
     */
    public static boolean demandeRejetee(CitoyenCompetence cc, boolean autreDemandeEnAttente) {
        return cc.getEtat() == EN_COURS && !autreDemandeEnAttente && passer(cc, REJETEE);
    }

    /** Contestation acceptée qui annule la décision favorable ayant fondé la validation. */
    public static boolean validationAnnulee(CitoyenCompetence cc) {
        if (cc.getEtat() != VALIDEE) {
            return false;
        }
        passer(cc, REJETEE);
        cc.setNiveauValide(null);
        cc.setValideeLe(null);
        cc.setValideJusquau(null);
        return true;
    }

    /** Validation arrivée à échéance (date de fin de validité dépassée). */
    public static boolean echeanceDepassee(CitoyenCompetence cc, LocalDate aujourdHui) {
        return cc.getEtat() == VALIDEE && cc.getValideJusquau() != null
                && cc.getValideJusquau().isBefore(aujourdHui) && passer(cc, A_REVALIDER);
    }

    /** Applique une transition autorisée ; refuse toute autre (IllegalStateException → 409). */
    static boolean passer(CitoyenCompetence cc, EtatCompetence cible) {
        EtatCompetence actuel = cc.getEtat();
        if (actuel == cible) {
            return false;
        }
        if (actuel == null || !actuel.peutPasserA(cible)) {
            throw new IllegalStateException("Transition d'état interdite pour une compétence : " + actuel + " → " + cible + ".");
        }
        cc.setEtat(cible);
        return true;
    }
}
