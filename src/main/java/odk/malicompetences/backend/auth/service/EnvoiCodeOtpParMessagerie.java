package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.entity.CanalVerification;
import odk.malicompetences.backend.messagerie.entity.TypeDestinataire;
import odk.malicompetences.backend.messagerie.service.MessagerieService;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Codes OTP par la messagerie découplée (cahier des charges v2.0, §4.1) : WhatsApp en phase 1, SMS en secours
 * ou en phase 2, email par sa passerelle. Le message part en file et n'est plus envoyé une fois le code expiré.
 */
@Component
public class EnvoiCodeOtpParMessagerie implements EnvoiCodeOtp {

    private final MessagerieService messagerie;
    private final int validiteMinutes;

    public EnvoiCodeOtpParMessagerie(MessagerieService messagerie,
                                     @Value("${app.otp.validite-minutes:10}") int validiteMinutes) {
        this.messagerie = messagerie;
        this.validiteMinutes = validiteMinutes;
    }

    @Override
    public void envoyer(Utilisateur utilisateur, CanalVerification canal, String code) {
        boolean email = canal == CanalVerification.EMAIL;
        messagerie.mettreEnFile(
                email ? TypeDestinataire.EMAIL : TypeDestinataire.TELEPHONE,
                email ? utilisateur.getEmail() : utilisateur.getTelephone(),
                texte(code, validiteMinutes),
                "CODE_OTP",
                LocalDateTime.now().plusMinutes(validiteMinutes));
    }

    @Override
    public boolean disponible(CanalVerification canal) {
        return messagerie.canalActif(canal == CanalVerification.EMAIL ? TypeDestinataire.EMAIL : TypeDestinataire.TELEPHONE);
    }

    static String texte(String code, int validiteMinutes) {
        return "MaliCompétences : votre code est " + code + ". Il expire dans " + validiteMinutes
                + " minutes. Ne le communiquez à personne.";
    }
}
