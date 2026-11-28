package odk.malicompetences.backend.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/** Code à usage unique permettant de réinitialiser un mot de passe oublié (le code n'est jamais stocké en clair). */
@Entity
@Table(name = "reset_password_token")
@Getter
@Setter
@NoArgsConstructor
public class ResetPasswordToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;

    @Column(name = "code_hash", nullable = false, length = 100)
    private String codeHash;

    /** Contact sur lequel le code a été envoyé : c'est le seul que la saisie du code prouve. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CanalVerification canal = CanalVerification.TELEPHONE;

    @Column(name = "expire_le", nullable = false)
    private LocalDateTime expireLe;

    @Column(nullable = false)
    private boolean utilise = false;

    @Column(nullable = false)
    private int tentatives = 0;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
    }
}
