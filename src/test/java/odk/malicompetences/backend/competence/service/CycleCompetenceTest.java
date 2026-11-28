package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static odk.malicompetences.backend.competence.entity.EtatCompetence.*;
import static org.junit.jupiter.api.Assertions.*;

/** États stricts du cahier des charges v2.0, §4.2. */
class CycleCompetenceTest {

    private static CitoyenCompetence en(EtatCompetence etat) {
        CitoyenCompetence cc = new CitoyenCompetence();
        cc.setEtat(etat);
        return cc;
    }

    /** Le tableau complet des transitions : toute autre est interdite. */
    private static final Map<EtatCompetence, Set<EtatCompetence>> ATTENDU = Map.of(
            NON_VERIFIEE, EnumSet.of(EN_COURS),
            EN_COURS, EnumSet.of(TESTEE, VALIDEE, REJETEE),
            TESTEE, EnumSet.of(EN_COURS, VALIDEE, REJETEE, A_REVALIDER),
            VALIDEE, EnumSet.of(REJETEE, A_REVALIDER),
            REJETEE, EnumSet.of(EN_COURS, VALIDEE),
            A_REVALIDER, EnumSet.of(EN_COURS));

    @ParameterizedTest
    @EnumSource(EtatCompetence.class)
    void seulesLesTransitionsDuCycleSontPermises(EtatCompetence depart) {
        for (EtatCompetence cible : EtatCompetence.values()) {
            if (cible == depart) continue;
            CitoyenCompetence cc = en(depart);
            if (ATTENDU.get(depart).contains(cible)) {
                assertTrue(CycleCompetence.passer(cc, cible), depart + " → " + cible);
                assertEquals(cible, cc.getEtat());
            } else {
                assertThrows(IllegalStateException.class, () -> CycleCompetence.passer(cc, cible), depart + " → " + cible);
                assertEquals(depart, cc.getEtat());
            }
        }
    }

    @Test
    void uneDeclarationEstNonVerifiee() {
        CitoyenCompetence cc = new CitoyenCompetence();
        CycleCompetence.declarer(cc);
        assertEquals(NON_VERIFIEE, cc.getEtat());
    }

    @Test
    void unePreuveEngageLaVerification() {
        for (EtatCompetence depart : EnumSet.of(NON_VERIFIEE, REJETEE, A_REVALIDER)) {
            CitoyenCompetence cc = en(depart);
            assertTrue(CycleCompetence.preuveDeposee(cc));
            assertEquals(EN_COURS, cc.getEtat());
        }
        // Une preuve de plus ne fait pas redescendre une compétence testée ou validée.
        for (EtatCompetence depart : EnumSet.of(EN_COURS, TESTEE, VALIDEE)) {
            CitoyenCompetence cc = en(depart);
            assertFalse(CycleCompetence.preuveDeposee(cc));
            assertEquals(depart, cc.getEtat());
        }
    }

    @Test
    void uneDemandeDEvaluationApresUnQcmRepasseEnCours() {
        CitoyenCompetence cc = en(TESTEE);
        assertTrue(CycleCompetence.evaluationDemandee(cc));
        assertEquals(EN_COURS, cc.getEtat());
        CitoyenCompetence validee = en(VALIDEE);
        assertFalse(CycleCompetence.evaluationDemandee(validee));
        assertEquals(VALIDEE, validee.getEtat());
    }

    @Test
    void unQcmReussiDonneLeBadgeTesteeSansInterventionHumaine() {
        CitoyenCompetence cc = en(NON_VERIFIEE);
        assertTrue(CycleCompetence.testReussi(cc));
        assertEquals(TESTEE, cc.getEtat());

        CitoyenCompetence enCours = en(EN_COURS);
        assertTrue(CycleCompetence.testReussi(enCours));
        assertEquals(TESTEE, enCours.getEtat());

        CitoyenCompetence validee = en(VALIDEE);
        assertFalse(CycleCompetence.testReussi(validee));
        assertEquals(VALIDEE, validee.getEtat());
    }

    @Test
    void unRejetNAboutitQueSiAucuneAutreDemandeNEstEnAttente() {
        CitoyenCompetence cc = en(EN_COURS);
        assertFalse(CycleCompetence.demandeRejetee(cc, true));
        assertEquals(EN_COURS, cc.getEtat());
        assertTrue(CycleCompetence.demandeRejetee(cc, false));
        assertEquals(REJETEE, cc.getEtat());
    }

    @Test
    void unRejetNEffacePasUnQcmReussiNiUneValidationObtenueAutrement() {
        for (EtatCompetence etat : EnumSet.of(TESTEE, VALIDEE)) {
            CitoyenCompetence cc = en(etat);
            assertFalse(CycleCompetence.demandeRejetee(cc, false));
            assertEquals(etat, cc.getEtat());
        }
    }

    @Test
    void uneContestationQuiAnnuleLaValidationRejetteLaCompetence() {
        CitoyenCompetence cc = en(VALIDEE);
        cc.setNiveauValide(NiveauCompetence.EXPERT);
        cc.setValideeLe(LocalDateTime.now());
        cc.setValideJusquau(LocalDate.now().plusYears(1));

        assertTrue(CycleCompetence.validationAnnulee(cc));

        assertEquals(REJETEE, cc.getEtat());
        assertNull(cc.getNiveauValide());
        assertNull(cc.getValideeLe());
        assertNull(cc.getValideJusquau());
    }

    @Test
    void uneValidationEchueEstARevalider() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 23);
        CitoyenCompetence echue = en(VALIDEE);
        echue.setValideJusquau(aujourdHui.minusDays(1));
        assertTrue(CycleCompetence.echeanceDepassee(echue, aujourdHui));
        assertEquals(A_REVALIDER, echue.getEtat());

        CitoyenCompetence valableAujourdHui = en(VALIDEE);
        valableAujourdHui.setValideJusquau(aujourdHui);
        assertFalse(CycleCompetence.echeanceDepassee(valableAujourdHui, aujourdHui));

        CitoyenCompetence sansEcheance = en(VALIDEE);
        assertFalse(CycleCompetence.echeanceDepassee(sansEcheance, aujourdHui));
        assertEquals(VALIDEE, sansEcheance.getEtat());
    }

    @Test
    void uneCompetenceARevaliderRepartParUneNouvelleVerification() {
        CitoyenCompetence cc = en(A_REVALIDER);
        assertTrue(CycleCompetence.evaluationDemandee(cc));
        assertTrue(CycleCompetence.validee(cc));
        assertEquals(VALIDEE, cc.getEtat());
    }
}
