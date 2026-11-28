package odk.malicompetences.backend.cohorte.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import odk.malicompetences.backend.citoyen.entity.Citoyen;

import java.util.UUID;

/** Membre certifié d'une cohorte : sa compétence, la validation créée et la ligne d'origine du fichier. */
@Entity
@Table(name = "cohorte_membre")
@Getter
@Setter
@NoArgsConstructor
public class CohorteMembre {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cohorte_id", nullable = false)
    private Cohorte cohorte;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citoyen_id", nullable = false)
    private Citoyen citoyen;

    @Column(name = "citoyen_competence_id", nullable = false)
    private UUID citoyenCompetenceId;

    @Column(name = "validation_id", nullable = false)
    private UUID validationId;

    @Column(nullable = false)
    private int ligne;

    /** Compte créé par l'import (activation par le citoyen avec son code de consentement). */
    @Column(name = "nouveau_compte", nullable = false)
    private boolean nouveauCompte;
}
