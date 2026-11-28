package odk.malicompetences.backend.testnumerique.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import odk.malicompetences.backend.competence.entity.Competence;

import java.util.UUID;

@Entity
@Table(name = "test_numerique")
@Getter @Setter @NoArgsConstructor
public class TestNumerique {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competence_id", nullable = false)
    private Competence competence;
    @Column(nullable = false, length = 200)
    private String titre;
    @Column(columnDefinition = "TEXT")
    private String description;
    /** Publié (true) ou brouillon/archivé (false) : seuls les tests publiés peuvent être passés. */
    @Column(nullable = false)
    private boolean actif = true;

    /** Durée accordée pour répondre (QCM chronométré). */
    @Column(name = "duree_minutes", nullable = false)
    private int dureeMinutes = 15;

    /** Nombre de questions tirées au hasard dans la banque ; null = toute la banque (dans un ordre aléatoire). */
    @Column(name = "nombre_questions")
    private Integer nombreQuestions;
}
