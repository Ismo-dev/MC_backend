package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.entity.CanalVerification;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;

/** Envoi d'un code de vérification (téléphone : WhatsApp puis SMS ; email : passerelle email). */
public interface EnvoiCodeOtp {

    void envoyer(Utilisateur utilisateur, CanalVerification canal, String code);

    /** Ce canal peut-il recevoir un code ? (faux si les envois vers ce type de contact sont désactivés) */
    default boolean disponible(CanalVerification canal) {
        return true;
    }
}
