package odk.malicompetences.backend.messagerie.service;

/**
 * Service de messagerie abstrait (« NotificationChannelInterface » du cahier des charges v2.0, §4.1) :
 * WhatsApp en phase 1, bascule configurable vers un opérateur SMS en phase 2, sans toucher au métier.
 */
public interface CanalMessagerie {

    /** Nom du canal tel qu'il apparaît dans la configuration et dans la file (whatsapp, sms, email, log). */
    String nom();

    /** Remet le message à la passerelle ; lève {@link EchecEnvoiException} si elle le refuse ou ne répond pas. */
    void envoyer(String destinataire, String message);
}
