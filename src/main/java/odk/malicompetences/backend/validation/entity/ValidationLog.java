package odk.malicompetences.backend.validation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Journal de validation (cahier des charges v2.0, §4.3) : chaque validation, rejet ou changement d'état
 * enregistre l'auteur, la date, la méthode et le motif. Une ligne n'est jamais modifiée ni supprimée :
 * toute modification crée une nouvelle entrée. {@link Immutable} : Hibernate ignore toute mise à jour.
 */
@Entity
@Immutable
@Table(name = "validation_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ValidationLog {

    @Id
    @Column(updatable = false)
    private UUID id;

    @Column(name = "citoyen_competence_id", nullable = false, updatable = false)
    private UUID citoyenCompetenceId;

    @Column(name = "validation_id", updatable = false)
    private UUID validationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private ActionJournal action;

    /** Méthode de preuve : type de validation (DIPLOME_VERIFIE, MAITRE_ARTISAN…), TEST_NUMERIQUE, COHORTE… */
    @Column(length = 40, updatable = false)
    private String methode;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat_avant", length = 30, updatable = false)
    private EtatCompetence etatAvant;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat_apres", nullable = false, length = 30, updatable = false)
    private EtatCompetence etatApres;

    /** Compte à l'origine de l'événement ; null = système (QCM corrigé automatiquement, échéance). */
    @Column(name = "auteur_id", updatable = false)
    private UUID auteurId;

    @Column(length = 1000, updatable = false)
    private String motif;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private LocalDateTime creeLe;

    public static ValidationLog nouvelle(UUID citoyenCompetenceId, UUID validationId, ActionJournal action,
                                         String methode, EtatCompetence etatAvant, EtatCompetence etatApres,
                                         UUID auteurId, String motif, LocalDateTime creeLe) {
        ValidationLog log = new ValidationLog();
        log.id = UUID.randomUUID();
        log.citoyenCompetenceId = citoyenCompetenceId;
        log.validationId = validationId;
        log.action = action;
        log.methode = methode;
        log.etatAvant = etatAvant;
        log.etatApres = etatApres;
        log.auteurId = auteurId;
        log.motif = motif == null || motif.isBlank() ? null
                : (motif.length() > 1000 ? motif.substring(0, 1000) : motif.trim());
        log.creeLe = creeLe;
        return log;
    }
}
