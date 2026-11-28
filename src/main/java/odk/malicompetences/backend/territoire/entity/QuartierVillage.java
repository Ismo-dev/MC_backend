package odk.malicompetences.backend.territoire.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/** Quartier ou village (cahier des charges v2.0, §2.2 : Région > Cercle > Commune > Quartier / Village). */
@Entity
@Table(name = "quartier_village")
@Getter
@Setter
@NoArgsConstructor
public class QuartierVillage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commune_id", nullable = false)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private Commune commune;

    @Column(nullable = false, length = 150)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeLocalite type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutLocalite statut;

    /** Citoyen qui l'a proposé ; null pour une entrée créée par l'administration. */
    @Column(name = "propose_par_id")
    private UUID proposeParId;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;
}
