package odk.malicompetences.backend.cohorte.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import odk.malicompetences.backend.organisation.entity.Organisation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Cohorte certifiée (cahier des charges v2.0, cohort:bulk_import) : travailleurs ou apprenants formés et certifiés
 * par une organisation accréditée pour une compétence ; chaque membre reçoit le statut « Certifié par Organisation ».
 */
@Entity
@Table(name = "cohorte")
@Getter
@Setter
@NoArgsConstructor
public class Cohorte {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organisation_id", nullable = false)
    private Organisation organisation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competence_id", nullable = false)
    private Competence competence;

    @Column(nullable = false, length = 200)
    private String intitule;

    /** Niveau certifié par défaut (une ligne du fichier peut en préciser un autre). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NiveauCompetence niveau;

    @Column(name = "date_formation")
    private LocalDate dateFormation;

    /** Fin de validité de la certification : au-delà, la compétence passe en A_REVALIDER. */
    @Column(name = "date_expiration")
    private LocalDate dateExpiration;

    @Column(name = "importee_par_id", nullable = false)
    private UUID importeeParId;

    @Column(name = "importee_le", nullable = false)
    private LocalDateTime importeeLe;

    @Column(name = "nombre_lignes", nullable = false)
    private int nombreLignes;

    @Column(name = "nombre_importes", nullable = false)
    private int nombreImportes;

    @Column(name = "nombre_nouveaux_comptes", nullable = false)
    private int nombreNouveauxComptes;

    @Column(name = "nombre_erreurs", nullable = false)
    private int nombreErreurs;
}
