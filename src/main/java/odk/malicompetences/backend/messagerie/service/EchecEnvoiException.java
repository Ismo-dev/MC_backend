package odk.malicompetences.backend.messagerie.service;

/** La passerelle a refusé le message ou n'a pas répondu : il sera retenté (ou basculé sur le canal de secours). */
public class EchecEnvoiException extends RuntimeException {
    public EchecEnvoiException(String message) {
        super(message);
    }

    public EchecEnvoiException(String message, Throwable cause) {
        super(message, cause);
    }
}
