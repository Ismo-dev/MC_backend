package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

import java.util.UUID;

/**
 * Nœud du référentiel DOME (ANPE Mali) — cahier des charges v2.0, §2.1 : une table unique auto-référencée
 * ({@code dome_node}) sur 5 niveaux, le niveau servant de discriminant :
 * <ol>
 *   <li>Branche d'activités, NAEMA révisée ({@link BrancheActivite}, code 2 chiffres) ;</li>
 *   <li>Famille professionnelle ({@link FamilleProfessionnelle}, code 4 chiffres) ;</li>
 *   <li>Sous-famille professionnelle ({@link SousFamilleProfessionnelle}, code 6 chiffres) ;</li>
 *   <li>Métier / emploi ({@link Metier}, code 8 chiffres, avec sa {@link FicheMetier}) ;</li>
 *   <li>Compétence opérationnelle ({@link CompetenceOperationnelle}, code du métier suivi de « -NN »).</li>
 * </ol>
 * Chaque code commence par celui de son parent (note de présentation du DOME, ANPE, mai 2026).
 * Profils, matching et QCM ciblent les niveaux 4 et 5 ({@link Competence}) ; les tableaux de bord agrègent aux niveaux 1-3.
 */
@Entity
@Table(name = "dome_node")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "niveau", discriminatorType = DiscriminatorType.INTEGER)
@Getter
@Setter
@NoArgsConstructor
public abstract class DomeNode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private DomeNode parent;

    /** Niveau 1 à 5 (lecture seule : fixé par la classe). */
    @Column(name = "niveau", insertable = false, updatable = false)
    private Integer niveau;

    /** Code officiel DOME (vide pour un nœud provisoire, en attendant l'import du fichier de l'ANPE). */
    @Column(length = 32, unique = true)
    private String code;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private boolean actif = true;

    /** Niveau DOME de ce type de nœud (1 à 5). */
    public abstract int niveauDome();

    /** Parent réel (sans mandataire Hibernate), du type attendu par le niveau. */
    protected <T extends DomeNode> T parentDe(Class<T> type) {
        Object p = parent == null ? null : Hibernate.unproxy(parent);
        return type.isInstance(p) ? type.cast(p) : null;
    }

    /** Ancêtre de ce nœud au niveau demandé (lui-même si c'est son niveau), ou null. */
    public DomeNode ancetre(int niveauVoulu) {
        DomeNode n = this;
        while (n != null && n.niveauDome() > niveauVoulu) {
            n = n.parent == null ? null : (DomeNode) Hibernate.unproxy(n.parent);
        }
        return n != null && n.niveauDome() == niveauVoulu ? n : null;
    }
}
