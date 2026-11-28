package odk.malicompetences.backend.common.config;

import jakarta.annotation.PostConstruct;
import odk.malicompetences.backend.messagerie.service.CanauxMessagerie;
import odk.malicompetences.backend.messagerie.service.MessagerieProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Refuse de démarrer en production avec une configuration de développement :
 * <ul>
 *   <li>identifiants de base root/root (DB_USERNAME, DB_PASSWORD) ;</li>
 *   <li>messagerie en mode « log » (les codes OTP finiraient dans les journaux du serveur) ou téléphone sans
 *       canal (aucun code ne pourrait être envoyé).</li>
 * </ul>
 */
@Configuration
@Profile("prod")
public class ControleConfigurationProduction {

    private final String utilisateurBase;
    private final String motDePasseBase;
    private final MessagerieProperties messagerie;
    private final String cleSignatureMedias;

    public ControleConfigurationProduction(@Value("${spring.datasource.username:}") String utilisateurBase,
                                           @Value("${spring.datasource.password:}") String motDePasseBase,
                                           MessagerieProperties messagerie,
                                           @Value("${app.media.signature-secret:}") String cleSignatureMedias) {
        this.utilisateurBase = utilisateurBase;
        this.motDePasseBase = motDePasseBase;
        this.messagerie = messagerie;
        this.cleSignatureMedias = cleSignatureMedias;
    }

    @PostConstruct
    void verifier() {
        List<String> erreurs = new ArrayList<>();
        if (estInterdit(utilisateurBase, motDePasseBase)) {
            erreurs.add("définissez DB_USERNAME et DB_PASSWORD (le compte root/root de développement est refusé)");
        }
        erreurs.addAll(erreursMessagerie(messagerie));
        if (cleSignatureMedias == null || cleSignatureMedias.isBlank()) {
            erreurs.add("définissez MEDIA_SIGNATURE_SECRET (32 caractères au moins) pour signer les liens des justificatifs");
        }
        if (!erreurs.isEmpty()) {
            throw new IllegalStateException("Configuration de production invalide : " + String.join(" ; ", erreurs) + ".");
        }
    }

    static boolean estInterdit(String utilisateur, String motDePasse) {
        return motDePasse == null || motDePasse.isBlank()
                || "root".equals(motDePasse)
                || "root".equalsIgnoreCase(utilisateur);
    }

    static List<String> erreursMessagerie(MessagerieProperties m) {
        List<String> erreurs = new ArrayList<>();
        String telephone = normal(m.canalTelephone());
        if (CanauxMessagerie.LOG.equals(telephone) || CanauxMessagerie.AUCUN.equals(telephone)) {
            erreurs.add("MESSAGERIE_CANAL_TELEPHONE doit être whatsapp ou sms (codes OTP)");
        }
        if (CanauxMessagerie.LOG.equals(normal(m.canalTelephoneSecours()))) {
            erreurs.add("MESSAGERIE_CANAL_TELEPHONE_SECOURS ne peut pas être log");
        }
        if (CanauxMessagerie.LOG.equals(normal(m.canalEmail()))) {
            erreurs.add("MESSAGERIE_CANAL_EMAIL doit être email ou aucun");
        }
        return erreurs;
    }

    private static String normal(String valeur) {
        return valeur == null ? "" : valeur.trim().toLowerCase(Locale.ROOT);
    }
}
