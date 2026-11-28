package odk.malicompetences.backend.messagerie.service;

import odk.malicompetences.backend.messagerie.entity.MessageSortant;
import odk.malicompetences.backend.messagerie.entity.StatutMessage;
import odk.malicompetences.backend.messagerie.repository.MessageSortantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Envoi asynchrone de la file (cahier des charges v2.0, §4.1) avec protection anti-ban :
 * débit maximal par minute, pause entre deux envois, nouvelles tentatives espacées (30 s, 1 min, 2 min…),
 * bascule sur le canal de secours si le principal échoue. Un message périmé n'est jamais envoyé.
 * <p>Conçu pour UNE instance de l'application (phase pilote) : avec plusieurs instances, réserver l'envoi à une seule.
 */
@Service
public class EnvoiFileMessages {

    private static final Logger log = LoggerFactory.getLogger(EnvoiFileMessages.class);
    private static final long PREMIER_REESSAI_SECONDES = 30;

    private final MessageSortantRepository file;
    private final CanauxMessagerie canaux;
    private final MessagerieProperties config;
    private final TransactionTemplate transaction;
    private final Clock horloge;

    @Autowired
    public EnvoiFileMessages(MessageSortantRepository file, CanauxMessagerie canaux, MessagerieProperties config,
                             PlatformTransactionManager transactions) {
        this(file, canaux, config, new TransactionTemplate(transactions), Clock.systemDefaultZone());
    }

    EnvoiFileMessages(MessageSortantRepository file, CanauxMessagerie canaux, MessagerieProperties config,
                      TransactionTemplate transaction, Clock horloge) {
        this.file = file;
        this.canaux = canaux;
        this.config = config;
        this.transaction = transaction;
        this.horloge = horloge;
    }

    /** Un passage : abandonne les messages périmés puis envoie ce que le débit autorise. Retourne le nombre envoyé. */
    @Scheduled(fixedDelayString = "${app.messagerie.frequence-ms:2000}")
    public int traiter() {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        transaction.executeWithoutResult(t -> file.findByStatutAndExpireLeBefore(StatutMessage.EN_ATTENTE, maintenant)
                .forEach(m -> {
                    m.clore(StatutMessage.EXPIRE, maintenant);
                    file.save(m);
                }));

        long envoyesDerniereMinute = file.countByStatutAndEnvoyeLeAfter(StatutMessage.ENVOYE, maintenant.minusMinutes(1));
        int possible = (int) Math.min(config.lotMax(), config.debitMaxParMinute() - envoyesDerniereMinute);
        if (possible <= 0) {
            return 0;
        }
        List<MessageSortant> lot = file.findByStatutAndProchaineTentativeLeLessThanEqualOrderByCreeLeAsc(
                StatutMessage.EN_ATTENTE, maintenant, PageRequest.of(0, possible));
        int envoyes = 0;
        for (MessageSortant message : lot) {
            if (envoyes > 0) {
                pause();
            }
            Boolean ok = transaction.execute(t -> envoyer(message));
            if (Boolean.TRUE.equals(ok)) {
                envoyes++;
            }
        }
        return envoyes;
    }

    /** Envoie un message : canal principal puis secours ; sinon nouvelle tentative plus tard ou échec définitif. */
    boolean envoyer(MessageSortant message) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        Optional<CanalMessagerie> principal = canaux.principal(message.getTypeDestinataire());
        if (principal.isEmpty()) {
            message.setDerniereErreur("Envois désactivés pour ce type de contact.");
            message.clore(StatutMessage.ECHEC, maintenant);
            file.save(message);
            return false;
        }
        String erreur = essayer(principal.get(), message);
        if (erreur != null) {
            Optional<CanalMessagerie> secours = canaux.secours(message.getTypeDestinataire());
            if (secours.isPresent()) {
                String erreurSecours = essayer(secours.get(), message);
                erreur = erreurSecours == null ? null : erreur + " | secours : " + erreurSecours;
            }
        }
        if (erreur == null) {
            message.clore(StatutMessage.ENVOYE, maintenant);
            file.save(message);
            return true;
        }
        message.setTentatives(message.getTentatives() + 1);
        message.setDerniereErreur(erreur.length() > 500 ? erreur.substring(0, 500) : erreur);
        if (message.getTentatives() >= config.maxTentatives()) {
            log.error("Message {} ({}) abandonné après {} tentatives : {}", message.getId(), message.getObjet(),
                    message.getTentatives(), erreur);
            message.clore(StatutMessage.ECHEC, maintenant);
        } else {
            long attente = PREMIER_REESSAI_SECONDES << (message.getTentatives() - 1);
            message.setProchaineTentativeLe(maintenant.plusSeconds(attente));
        }
        file.save(message);
        return false;
    }

    /** Retourne null si le canal a accepté le message, sinon la raison de l'échec. */
    private static String essayer(CanalMessagerie canal, MessageSortant message) {
        try {
            canal.envoyer(message.getDestinataire(), message.getContenu());
            message.setCanalUtilise(canal.nom());
            return null;
        } catch (RuntimeException e) {
            log.warn("Échec d'envoi {} par {} : {}", message.getObjet(), canal.nom(), e.getMessage());
            return canal.nom() + " : " + e.getMessage();
        }
    }

    private void pause() {
        if (config.intervalleMs() <= 0) return;
        try {
            Thread.sleep(config.intervalleMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
