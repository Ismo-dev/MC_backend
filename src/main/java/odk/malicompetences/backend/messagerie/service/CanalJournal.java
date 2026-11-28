package odk.malicompetences.backend.messagerie.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Développement uniquement : le message est écrit dans la console. Refusé en production. */
public class CanalJournal implements CanalMessagerie {

    private static final Logger log = LoggerFactory.getLogger(CanalJournal.class);

    @Override
    public String nom() {
        return "log";
    }

    @Override
    public void envoyer(String destinataire, String message) {
        log.warn("[DEV] Message pour {} : {}", destinataire, message);
    }
}
