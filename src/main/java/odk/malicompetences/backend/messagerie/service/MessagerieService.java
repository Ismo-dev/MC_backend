package odk.malicompetences.backend.messagerie.service;

import odk.malicompetences.backend.messagerie.entity.MessageSortant;
import odk.malicompetences.backend.messagerie.entity.TypeDestinataire;
import odk.malicompetences.backend.messagerie.repository.MessageSortantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Point d'entrée du métier pour envoyer un message (code OTP, consentement, alerte critique).
 * Le message est mis en FILE dans la transaction en cours : il ne part que si l'opération métier réussit,
 * puis l'envoi asynchrone ({@link EnvoiFileMessages}) le remet à la passerelle à débit limité.
 */
@Service
public class MessagerieService {

    private final MessageSortantRepository file;
    private final CanauxMessagerie canaux;
    private final Clock horloge;

    @org.springframework.beans.factory.annotation.Autowired
    public MessagerieService(MessageSortantRepository file, CanauxMessagerie canaux) {
        this(file, canaux, Clock.systemDefaultZone());
    }

    MessagerieService(MessageSortantRepository file, CanauxMessagerie canaux, Clock horloge) {
        this.file = file;
        this.canaux = canaux;
        this.horloge = horloge;
    }

    /** Ce type de contact peut-il recevoir des messages (canal différent de « aucun ») ? */
    public boolean canalActif(TypeDestinataire type) {
        return canaux.actif(type);
    }

    /**
     * Met un message en file. {@code expireLe} : au-delà, le message est abandonné sans envoi (code périmé).
     * Retourne faux si les envois vers ce type de contact sont désactivés.
     */
    @Transactional
    public boolean mettreEnFile(TypeDestinataire type, String destinataire, String contenu, String objet,
                                LocalDateTime expireLe) {
        if (!canaux.actif(type) || destinataire == null || destinataire.isBlank()) {
            return false;
        }
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        MessageSortant message = new MessageSortant();
        message.setTypeDestinataire(type);
        message.setDestinataire(destinataire.trim());
        message.setContenu(contenu);
        message.setObjet(objet);
        message.setCreeLe(maintenant);
        message.setProchaineTentativeLe(maintenant);
        message.setExpireLe(expireLe);
        file.save(message);
        return true;
    }
}
