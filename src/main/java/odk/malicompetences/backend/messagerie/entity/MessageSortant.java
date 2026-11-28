package odk.malicompetences.backend.messagerie.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Message en file d'attente (cahier des charges v2.0, §4.1 : « file d'attente asynchrone anti-ban »).
 * Le contenu (qui peut contenir un code) est effacé dès l'envoi, l'échec définitif ou l'expiration.
 */
@Entity
@Table(name = "message_sortant")
@Getter
@Setter
@NoArgsConstructor
public class MessageSortant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_destinataire", nullable = false, length = 20)
    private TypeDestinataire typeDestinataire;

    @Column(nullable = false)
    private String destinataire;

    @Column(length = 1000)
    private String contenu;

    /** Nature du message (CODE_OTP, CONSENTEMENT…) : reste lisible après effacement du contenu. */
    @Column(nullable = false, length = 40)
    private String objet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutMessage statut = StatutMessage.EN_ATTENTE;

    @Column(nullable = false)
    private int tentatives;

    @Column(name = "prochaine_tentative_le", nullable = false)
    private LocalDateTime prochaineTentativeLe;

    /** Au-delà, le message n'a plus d'utilité (code expiré) : il n'est pas envoyé. */
    @Column(name = "expire_le")
    private LocalDateTime expireLe;

    @Column(name = "canal_utilise", length = 20)
    private String canalUtilise;

    @Column(name = "derniere_erreur", length = 500)
    private String derniereErreur;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;

    @Column(name = "envoye_le")
    private LocalDateTime envoyeLe;

    /** Fin de vie du message : le texte n'est plus conservé. */
    public void clore(StatutMessage statutFinal, LocalDateTime le) {
        this.statut = statutFinal;
        this.contenu = null;
        if (statutFinal == StatutMessage.ENVOYE) {
            this.envoyeLe = le;
        }
    }
}
