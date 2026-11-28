package odk.malicompetences.backend.talent.service;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import odk.malicompetences.backend.experience.entity.Experience;
import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Score de correspondance 0-100 (cahier des charges v2.0, §4.5 ; barème validé en décision D3) :
 * <pre>
 *   40 % compétences   part des compétences du besoin détenues au niveau minimum demandé
 *   30 % vérification  VALIDEE 100 · TESTEE 70 · EN_COURS 30 · autres 0 (moyenne sur les compétences demandées)
 *   20 % proximité     même commune 100 · même cercle 70 · même région 40 · ailleurs ou diaspora 0 (besoin sans zone : 100)
 *   10 % expérience    années d'expérience liées à ces compétences : 0 an = 0, 5 ans et plus = 100, linéaire entre les deux
 * </pre>
 * Une compétence déclarée correspond à une exigence si c'est le même nœud DOME ou un nœud plus précis en dessous
 * (une compétence de niveau 5 satisfait l'appellation métier de niveau 4 qui la contient).
 */
public final class ScoreCorrespondance {

    public static final int POIDS_COMPETENCES = 40, POIDS_VERIFICATION = 30, POIDS_PROXIMITE = 20, POIDS_EXPERIENCE = 10;
    static final int ANNEES_EXPERIENCE_MAX = 5;

    private ScoreCorrespondance() {
    }

    public record Detail(int total, int competences, int verification, int proximite, int experience,
                         List<String> correspondantes, List<String> manquantes) {

        /** Détail enregistré dans le suivi des talents (colonne JSON). */
        public String json() {
            return "{\"total\":" + total + ",\"competences\":" + competences + ",\"verification\":" + verification
                    + ",\"proximite\":" + proximite + ",\"experience\":" + experience
                    + ",\"poids\":{\"competences\":" + POIDS_COMPETENCES + ",\"verification\":" + POIDS_VERIFICATION
                    + ",\"proximite\":" + POIDS_PROXIMITE + ",\"experience\":" + POIDS_EXPERIENCE + "}}";
        }
    }

    public static Detail calculer(Besoin besoin, List<BesoinCompetence> exigences, Citoyen citoyen,
                                  List<CitoyenCompetence> declarees, List<Experience> experiences, LocalDate aujourdHui) {
        if (exigences.isEmpty()) {
            return new Detail(0, 0, 0, 0, 0, List.of(), List.of());
        }
        int satisfaites = 0, sommeVerification = 0;
        Set<UUID> utiles = new HashSet<>();
        List<String> correspondantes = new ArrayList<>(), manquantes = new ArrayList<>();
        for (BesoinCompetence exigence : exigences) {
            List<CitoyenCompetence> candidates = declarees.stream().filter(cc -> couvre(exigence, cc)).toList();
            candidates.forEach(cc -> utiles.add(cc.getId()));
            Optional<CitoyenCompetence> auNiveau = candidates.stream()
                    .filter(cc -> niveauEffectif(cc).ordinal() >= exigence.getNiveauMinimum().ordinal())
                    .max((a, b) -> Integer.compare(points(a.getEtat()), points(b.getEtat())));
            if (auNiveau.isPresent()) {
                satisfaites++;
                sommeVerification += points(auNiveau.get().getEtat());
                correspondantes.add(exigence.getCompetence().getNom());
            } else {
                manquantes.add(exigence.getCompetence().getNom());
            }
        }
        int competences = Math.round(satisfaites * 100f / exigences.size());
        int verification = Math.round((float) sommeVerification / exigences.size());
        int proximite = proximite(besoin, citoyen);
        int experience = experience(experiences, utiles, aujourdHui);
        int total = Math.round((POIDS_COMPETENCES * competences + POIDS_VERIFICATION * verification
                + POIDS_PROXIMITE * proximite + POIDS_EXPERIENCE * experience) / 100f);
        return new Detail(total, competences, verification, proximite, experience, correspondantes, manquantes);
    }

    /** Même nœud DOME, ou nœud déclaré plus précis situé sous le nœud exigé. */
    static boolean couvre(BesoinCompetence exigence, CitoyenCompetence cc) {
        DomeNode exige = exigence.getCompetence();
        DomeNode ancetre = cc.getCompetence().ancetre(exige.niveauDome());
        return ancetre != null && ancetre.getId().equals(exige.getId());
    }

    /** Niveau validé s'il existe (validation), sinon niveau déclaré. */
    static NiveauCompetence niveauEffectif(CitoyenCompetence cc) {
        return cc.getNiveauValide() != null && cc.getEtat() == EtatCompetence.VALIDEE ? cc.getNiveauValide() : cc.getNiveau();
    }

    static int points(EtatCompetence etat) {
        if (etat == null) return 0;
        return switch (etat) {
            case VALIDEE -> 100;
            case TESTEE -> 70;
            case EN_COURS -> 30;
            default -> 0;
        };
    }

    static int proximite(Besoin besoin, Citoyen citoyen) {
        Commune lieu = besoin.getCommune();
        Territoire zone = besoin.getRegion();
        if (lieu == null && zone == null) {
            return 100;   // besoin national : la distance ne départage pas
        }
        Commune chez = citoyen.getCommune();
        if (chez == null || citoyen.estDiaspora()) {
            return 0;
        }
        if (lieu != null) {
            if (lieu.getId().equals(chez.getId())) return 100;
            if (lieu.getCercle() != null && chez.getCercle() != null && lieu.getCercle().getId().equals(chez.getCercle().getId())) return 70;
            if (lieu.getRegion() != null && chez.getRegion() != null && lieu.getRegion().getId().equals(chez.getRegion().getId())) return 40;
            return 0;
        }
        // Besoin à l'échelle d'un territoire : y résider = dans la zone.
        if (zone.getNiveau() == NiveauTerritoire.CERCLE) {
            if (chez.getCercle() != null && chez.getCercle().getId().equals(zone.getId())) return 100;
            Territoire regionDuCercle = zone.getParent();
            return regionDuCercle != null && chez.getRegion() != null && chez.getRegion().getId().equals(regionDuCercle.getId()) ? 40 : 0;
        }
        return chez.getRegion() != null && chez.getRegion().getId().equals(zone.getId()) ? 100 : 0;
    }

    /** Années cumulées des expériences rattachées aux compétences utiles (en cours = jusqu'à aujourd'hui). */
    static int experience(List<Experience> experiences, Set<UUID> competencesUtiles, LocalDate aujourdHui) {
        long jours = 0;
        for (Experience e : experiences) {
            boolean liee = e.getCompetences().stream().anyMatch(cc -> competencesUtiles.contains(cc.getId()));
            if (!liee || e.getDateDebut() == null) continue;
            LocalDate fin = Boolean.TRUE.equals(e.getEnCours()) || e.getDateFin() == null ? aujourdHui : e.getDateFin();
            if (fin.isAfter(e.getDateDebut())) {
                jours += ChronoUnit.DAYS.between(e.getDateDebut(), fin);
            }
        }
        double annees = jours / 365.25;
        return (int) Math.round(Math.min(annees, ANNEES_EXPERIENCE_MAX) * 100 / ANNEES_EXPERIENCE_MAX);
    }
}
