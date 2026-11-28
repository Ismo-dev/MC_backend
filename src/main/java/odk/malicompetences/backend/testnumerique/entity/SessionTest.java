package odk.malicompetences.backend.testnumerique.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import odk.malicompetences.backend.citoyen.entity.Citoyen;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Passage d'un QCM chronométré (cahier des charges v2.0, §4.3) : questions tirées au hasard dans la banque,
 * échéance, issue. La correction ne porte que sur les questions tirées.
 */
@Entity
@Table(name = "session_test")
@Getter
@Setter
@NoArgsConstructor
public class SessionTest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false)
    private TestNumerique test;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citoyen_id", nullable = false)
    private Citoyen citoyen;

    /** Identifiants des questions tirées, dans l'ordre présenté, séparés par des virgules. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String questions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutSession statut = StatutSession.EN_COURS;

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private LocalDateTime echeance;

    @Column(name = "terminee_le")
    private LocalDateTime termineeLe;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resultat_id")
    private ResultatTest resultat;

    public List<UUID> questionsTirees() {
        return questions == null || questions.isBlank() ? List.of()
                : Arrays.stream(questions.split(",")).map(String::trim).map(UUID::fromString).toList();
    }

    public void definirQuestionsTirees(List<UUID> ids) {
        this.questions = ids.stream().map(UUID::toString).collect(Collectors.joining(","));
    }
}
