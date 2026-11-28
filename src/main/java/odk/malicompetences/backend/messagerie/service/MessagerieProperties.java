package odk.malicompetences.backend.messagerie.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuration de la messagerie découplée (cahier des charges v2.0, §4.1), préfixe {@code app.messagerie}.
 * Canaux : {@code whatsapp}, {@code sms}, {@code email} (connecteur HTTP générique), {@code log} (développement :
 * message écrit dans la console), {@code aucun} (pas d'envoi).
 *
 * @param canalTelephone        canal principal des téléphones (WhatsApp-first en phase 1)
 * @param canalTelephoneSecours canal de bascule si le principal échoue (ex. sms) ; vide = aucun
 * @param canalEmail            canal des adresses email
 * @param debitMaxParMinute     messages au plus par minute, tous canaux (anti-ban)
 * @param intervalleMs          pause entre deux envois (anti-ban)
 * @param lotMax                messages traités au plus par passage
 * @param maxTentatives         tentatives avant échec définitif
 */
@ConfigurationProperties(prefix = "app.messagerie")
public record MessagerieProperties(
        @DefaultValue("log") String canalTelephone,
        @DefaultValue("") String canalTelephoneSecours,
        @DefaultValue("log") String canalEmail,
        @DefaultValue("20") int debitMaxParMinute,
        @DefaultValue("1500") long intervalleMs,
        @DefaultValue("10") int lotMax,
        @DefaultValue("5") int maxTentatives,
        @DefaultValue PasserelleHttp whatsapp,
        @DefaultValue PasserelleHttp sms,
        @DefaultValue PasserelleHttp email
) {

    /**
     * Passerelle HTTP générique : un POST par message.
     *
     * @param url          adresse de la passerelle (obligatoire si le canal est utilisé)
     * @param enteteAuth   nom de l'en-tête d'authentification (Authorization, apikey, X-Api-Key…)
     * @param jeton        valeur de l'en-tête (ex. « Bearer abc… ») ; vide = pas d'en-tête
     * @param corps        modèle du corps JSON ; {{destinataire}} et {{message}} sont remplacés (valeurs échappées)
     * @param delaiMs      délai maximal de réponse de la passerelle
     */
    public record PasserelleHttp(
            @DefaultValue("") String url,
            @DefaultValue("Authorization") String enteteAuth,
            @DefaultValue("") String jeton,
            @DefaultValue("{\"destinataire\":\"{{destinataire}}\",\"message\":\"{{message}}\"}") String corps,
            @DefaultValue("10000") long delaiMs
    ) {
    }
}
