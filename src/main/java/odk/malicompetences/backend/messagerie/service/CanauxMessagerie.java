package odk.malicompetences.backend.messagerie.service;

import odk.malicompetences.backend.messagerie.entity.TypeDestinataire;

import java.util.Locale;
import java.util.Optional;

/**
 * Canaux choisis par configuration : principal et secours pour les téléphones, canal des emails.
 * Une configuration incohérente (canal inconnu, URL absente) empêche le démarrage.
 */
public class CanauxMessagerie {

    public static final String AUCUN = "aucun";
    public static final String LOG = "log";

    private final CanalMessagerie telephone;
    private final CanalMessagerie telephoneSecours;
    private final CanalMessagerie email;

    public CanauxMessagerie(MessagerieProperties config) {
        this.telephone = creer(config.canalTelephone(), config);
        this.telephoneSecours = config.canalTelephoneSecours() == null || config.canalTelephoneSecours().isBlank()
                ? null : creer(config.canalTelephoneSecours(), config);
        this.email = creer(config.canalEmail(), config);
    }

    public CanauxMessagerie(CanalMessagerie telephone, CanalMessagerie telephoneSecours, CanalMessagerie email) {
        this.telephone = telephone;
        this.telephoneSecours = telephoneSecours;
        this.email = email;
    }

    /** Canal principal pour ce type de contact ; vide si les envois sont désactivés (« aucun »). */
    public Optional<CanalMessagerie> principal(TypeDestinataire type) {
        return Optional.ofNullable(type == TypeDestinataire.EMAIL ? email : telephone);
    }

    /** Canal de bascule (téléphone uniquement). */
    public Optional<CanalMessagerie> secours(TypeDestinataire type) {
        return type == TypeDestinataire.TELEPHONE ? Optional.ofNullable(telephoneSecours) : Optional.empty();
    }

    public boolean actif(TypeDestinataire type) {
        return principal(type).isPresent();
    }

    static CanalMessagerie creer(String nom, MessagerieProperties config) {
        String n = nom == null ? LOG : nom.trim().toLowerCase(Locale.ROOT);
        return switch (n) {
            case AUCUN -> null;
            case LOG -> new CanalJournal();
            case "whatsapp" -> new CanalHttp("whatsapp", config.whatsapp());
            case "sms" -> new CanalHttp("sms", config.sms());
            case "email" -> new CanalHttp("email", config.email());
            default -> throw new IllegalStateException("Canal de messagerie inconnu : « " + nom
                    + " » (valeurs : whatsapp, sms, email, log, aucun).");
        };
    }
}
