package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

/**
 * Nœud DOME déclarable : niveau 4 ({@link Metier}, appellation métier / spécialité) ou niveau 5
 * ({@link CompetenceOperationnelle}). C'est ce que les citoyens déclarent, que les besoins demandent, que les QCM
 * évaluent et que le matching compare (cahier des charges v2.0, §2.1 : « niveaux 4 et 5 »).
 */
@Entity
@Getter
@Setter
public abstract class Competence extends DomeNode {

    /**
     * Secteurs par lesquels cette compétence peut s'acquérir, séparés par une virgule : « FORMEL,INFORMEL » (défaut)
     * ou « FORMEL » seul (ex. science des données, qui suppose une formation).
     */
    @Column(name = "parcours_possibles", length = 30)
    private String parcoursPossibles = "FORMEL,INFORMEL";

    /** Appellation métier (niveau 4) dont relève ce nœud : lui-même pour un métier. */
    public abstract Metier getMetier();

    /** Branche d'activités (niveau 1, le « secteur » de l'application) de ce nœud, ou null. */
    public BrancheActivite getBrancheActivite() {
        DomeNode n = ancetre(1);
        return n instanceof BrancheActivite b ? b : null;
    }

    /** Secteurs possibles sous forme de liste (jamais vide). */
    public java.util.List<ParcoursCompetence> getParcoursAutorises() {
        if (parcoursPossibles == null || parcoursPossibles.isBlank()) {
            return java.util.List.of(ParcoursCompetence.FORMEL, ParcoursCompetence.INFORMEL);
        }
        java.util.List<ParcoursCompetence> liste = java.util.Arrays.stream(parcoursPossibles.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(ParcoursCompetence::valueOf)
                .distinct()
                .sorted()
                .toList();
        return liste.isEmpty() ? java.util.List.of(ParcoursCompetence.FORMEL, ParcoursCompetence.INFORMEL) : liste;
    }

    public void setParcoursAutorises(java.util.Collection<ParcoursCompetence> parcours) {
        this.parcoursPossibles = parcours == null || parcours.isEmpty()
                ? "FORMEL,INFORMEL"
                : parcours.stream().distinct().sorted().map(Enum::name).collect(java.util.stream.Collectors.joining(","));
    }
}
