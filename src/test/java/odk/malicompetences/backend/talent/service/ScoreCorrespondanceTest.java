package odk.malicompetences.backend.talent.service;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.experience.entity.Experience;
import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Barème du score de correspondance (cahier des charges v2.0, §4.5 ; décision D3). */
class ScoreCorrespondanceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 25);

    private Metier electricien;
    private CompetenceOperationnelle cablage, tableau;
    private Territoire segou, kayes, cercleSegou, cercleBla;
    private Commune segouCentre, pelengana, bla, kayesCentre;

    private static <T extends DomeNode> T noeud(T n, String nom, DomeNode parent) {
        n.setId(UUID.randomUUID());
        n.setNom(nom);
        n.setParent(parent);
        return n;
    }

    private static Territoire territoire(String nom, NiveauTerritoire niveau, Territoire parent) {
        Territoire t = new Territoire();
        t.setId(UUID.randomUUID());
        t.setNom(nom);
        t.setNiveau(niveau);
        t.setParent(parent);
        return t;
    }

    private static Commune commune(String nom, Territoire region, Territoire cercle) {
        Commune c = new Commune();
        c.setId(UUID.randomUUID());
        c.setNom(nom);
        c.setRegion(region);
        c.setCercle(cercle);
        return c;
    }

    @BeforeEach
    void preparer() {
        BrancheActivite energie = noeud(new BrancheActivite(), "ÉNERGIE", null);
        FamilleProfessionnelle f = noeud(new FamilleProfessionnelle(), "Électricité", energie);
        SousFamilleProfessionnelle sf = noeud(new SousFamilleProfessionnelle(), "Installation", f);
        electricien = noeud(new Metier(), "Électricien bâtiment", sf);
        cablage = noeud(new CompetenceOperationnelle(), "Câbler", electricien);
        tableau = noeud(new CompetenceOperationnelle(), "Monter un tableau", electricien);
        segou = territoire("Ségou", NiveauTerritoire.REGION, null);
        kayes = territoire("Kayes", NiveauTerritoire.REGION, null);
        cercleSegou = territoire("Cercle de Ségou", NiveauTerritoire.CERCLE, segou);
        cercleBla = territoire("Cercle de Bla", NiveauTerritoire.CERCLE, segou);
        segouCentre = commune("Ségou", segou, cercleSegou);
        pelengana = commune("Pelengana", segou, cercleSegou);
        bla = commune("Bla", segou, cercleBla);
        kayesCentre = commune("Kayes", kayes, null);
    }

    private static BesoinCompetence exige(Competence c, NiveauCompetence minimum) {
        BesoinCompetence b = new BesoinCompetence();
        b.setCompetence(c);
        b.setNiveauMinimum(minimum);
        b.setQuantite(1);
        return b;
    }

    private static CitoyenCompetence detient(Competence c, NiveauCompetence niveau, EtatCompetence etat) {
        CitoyenCompetence cc = new CitoyenCompetence();
        cc.setId(UUID.randomUUID());
        cc.setCompetence(c);
        cc.setNiveau(niveau);
        cc.setEtat(etat);
        return cc;
    }

    private static Citoyen habitant(Commune commune) {
        Citoyen c = new Citoyen();
        c.setCommune(commune);
        return c;
    }

    private static Besoin besoinA(Commune lieu) {
        Besoin b = new Besoin();
        b.setCommune(lieu);
        return b;
    }

    @Test
    void unProfilParfaitObtientCent() {
        Experience e = new Experience();
        CitoyenCompetence c1 = detient(cablage, NiveauCompetence.EXPERT, EtatCompetence.VALIDEE);
        e.setCompetences(Set.of(c1));
        e.setDateDebut(AUJOURDHUI.minusYears(6));
        e.setEnCours(true);
        var d = ScoreCorrespondance.calculer(besoinA(segouCentre), List.of(exige(cablage, NiveauCompetence.INTERMEDIAIRE)),
                habitant(segouCentre), List.of(c1), List.of(e), AUJOURDHUI);
        assertEquals(100, d.total());
        assertEquals(List.of("Câbler"), d.correspondantes());
        assertTrue(d.json().contains("\"poids\":{\"competences\":40,\"verification\":30,\"proximite\":20,\"experience\":10}"));
    }

    @Test
    void lesQuatreCriteresSontPonderes40_30_20_10() {
        // 1 compétence sur 2 au niveau (50), TESTEE (70/2 = 35), même cercle (70), 2,5 ans (50).
        CitoyenCompetence c1 = detient(cablage, NiveauCompetence.EXPERT, EtatCompetence.TESTEE);
        CitoyenCompetence c2 = detient(tableau, NiveauCompetence.INTERMEDIAIRE, EtatCompetence.VALIDEE);
        Experience e = new Experience();
        e.setCompetences(Set.of(c1));
        e.setDateDebut(AUJOURDHUI.minusDays(913));
        e.setDateFin(AUJOURDHUI);
        e.setEnCours(false);
        var d = ScoreCorrespondance.calculer(besoinA(segouCentre),
                List.of(exige(cablage, NiveauCompetence.EXPERT), exige(tableau, NiveauCompetence.EXPERT)),
                habitant(pelengana), List.of(c1, c2), List.of(e), AUJOURDHUI);
        assertEquals(50, d.competences());
        assertEquals(35, d.verification());
        assertEquals(70, d.proximite());
        assertEquals(50, d.experience());
        assertEquals(Math.round((40 * 50 + 30 * 35 + 20 * 70 + 10 * 50) / 100f), d.total());
        assertEquals(List.of("Monter un tableau"), d.manquantes(), "niveau INTERMEDIAIRE insuffisant");
    }

    @Test
    void lEtatDeVerificationSuitLeBaremeD3() {
        assertEquals(100, ScoreCorrespondance.points(EtatCompetence.VALIDEE));
        assertEquals(70, ScoreCorrespondance.points(EtatCompetence.TESTEE));
        assertEquals(30, ScoreCorrespondance.points(EtatCompetence.EN_COURS));
        assertEquals(0, ScoreCorrespondance.points(EtatCompetence.NON_VERIFIEE));
    }

    @Test
    void laProximiteVaDeLaCommuneALaRegion() {
        Besoin b = besoinA(segouCentre);
        assertEquals(100, ScoreCorrespondance.proximite(b, habitant(segouCentre)));
        assertEquals(70, ScoreCorrespondance.proximite(b, habitant(pelengana)));
        assertEquals(40, ScoreCorrespondance.proximite(b, habitant(bla)));
        assertEquals(0, ScoreCorrespondance.proximite(b, habitant(kayesCentre)));
        Citoyen diaspora = habitant(segouCentre);
        diaspora.setPaysResidence("FR");
        assertEquals(0, ScoreCorrespondance.proximite(b, diaspora));
        assertEquals(100, ScoreCorrespondance.proximite(new Besoin(), habitant(kayesCentre)), "besoin national");
    }

    @Test
    void uneCompetencePlusPreciseSatisfaitLeMetierDemande() {
        var d = ScoreCorrespondance.calculer(new Besoin(), List.of(exige(electricien, NiveauCompetence.DEBUTANT)),
                habitant(null), List.of(detient(cablage, NiveauCompetence.DEBUTANT, EtatCompetence.EN_COURS)), List.of(), AUJOURDHUI);
        assertEquals(100, d.competences());
        assertEquals(30, d.verification());
        assertEquals(0, ScoreCorrespondance.calculer(new Besoin(), List.of(), habitant(null), List.of(), List.of(), AUJOURDHUI).total());
    }
}
