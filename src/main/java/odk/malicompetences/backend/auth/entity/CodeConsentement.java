package odk.malicompetences.backend.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Code de consentement d'un enrôlement assisté (cahier des charges v2.0, §4.1) : envoyé au citoyen par
 * WhatsApp/SMS, communiqué par lui à l'agent qui le saisit. Haché, à usage unique, nombre d'essais limité.
 */
@Entity
@Table(name = "code_consentement")
@Getter
@Setter
@NoArgsConstructor
public class CodeConsentement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "code_hash", nullable = false, length = 100)
    private String codeHash;

    @Column(name = "expire_le", nullable = false)
    private LocalDateTime expireLe;

    @Column(nullable = false)
    private int tentatives;

    @Column(name = "utilise_le")
    private LocalDateTime utiliseLe;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;
}
