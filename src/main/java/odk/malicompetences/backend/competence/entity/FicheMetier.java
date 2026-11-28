package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Fiche emploi / métier du DOME (note de présentation du DOME, ANPE, mai 2026, §3.4 ; rubriques du portail
 * domeanpe.ml). Une fiche par métier / emploi (niveau 4). Les rubriques sont du texte libre ; seule une fiche publiée
 * est visible du public.
 */
@Entity
@Table(name = "fiche_metier")
@Getter
@Setter
@NoArgsConstructor
public class FicheMetier {

    @Id
    @Column(name = "metier_id")
    private UUID metierId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "metier_id")
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private Metier metier;

    // a) Identification
    /** Ancien code ROAME, si connu. */
    @Column(name = "code_roame", length = 20)
    private String codeRoame;
    @Column(name = "differentes_appellations", columnDefinition = "TEXT")
    private String differentesAppellations;
    @Column(name = "a_ne_pas_confondre", columnDefinition = "TEXT")
    private String aNePasConfondre;

    // b) Conditions générales (régulièrement)
    @Column(columnDefinition = "TEXT")
    private String definition;
    @Column(name = "conditions_generales_exercice", columnDefinition = "TEXT")
    private String conditionsGeneralesExercice;
    @Column(name = "conditions_acces_metier", columnDefinition = "TEXT")
    private String conditionsAccesMetier;
    /** Compétences techniques de base : savoirs et savoir-faire indispensables. */
    @Column(columnDefinition = "TEXT")
    private String savoir;
    @Column(name = "taches_principales", columnDefinition = "TEXT")
    private String tachesPrincipales;
    @Column(name = "competences_associees", columnDefinition = "TEXT")
    private String competencesAssociees;
    /** Capacités liées à l'emploi (savoir-être). */
    @Column(name = "capacites_liees_emploi", columnDefinition = "TEXT")
    private String capacitesLieesEmploi;

    // c) Conditions spécifiques (occasionnellement)
    @Column(name = "activites_specifiques", columnDefinition = "TEXT")
    private String activitesSpecifiques;
    @Column(name = "lieux_exercice", columnDefinition = "TEXT")
    private String lieuxExercice;
    @Column(name = "conditions_particulieres_travail", columnDefinition = "TEXT")
    private String conditionsParticulieresTravail;

    // d) Moyens d'exercice
    @Column(name = "moyens_exercice", columnDefinition = "TEXT")
    private String moyensExercice;

    @Column(nullable = false)
    private boolean publiee;

    @Column(name = "modifiee_le", nullable = false)
    private LocalDateTime modifieeLe;
}
