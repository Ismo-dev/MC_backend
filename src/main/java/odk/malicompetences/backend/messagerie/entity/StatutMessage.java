package odk.malicompetences.backend.messagerie.entity;

public enum StatutMessage {
    /** En file : sera envoyé au prochain passage (débit limité). */
    EN_ATTENTE,
    /** Remis à la passerelle. */
    ENVOYE,
    /** Toutes les tentatives (et le canal de secours) ont échoué. */
    ECHEC,
    /** Plus utile (code expiré avant l'envoi) : abandonné sans envoi. */
    EXPIRE
}
