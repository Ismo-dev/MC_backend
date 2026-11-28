package odk.malicompetences.backend.common.config;

import odk.malicompetences.backend.messagerie.service.MessagerieProperties;
import odk.malicompetences.backend.messagerie.service.MessagerieProperties.PasserelleHttp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ControleConfigurationProductionTest {

    private static MessagerieProperties messagerie(String telephone, String secours, String email) {
        PasserelleHttp p = new PasserelleHttp("http://passerelle", "Authorization", "", "{}", 1000);
        return new MessagerieProperties(telephone, secours, email, 20, 0, 10, 5, p, p, p);
    }

    @Test
    void lesCodesNePeuventPasFinirDansLesJournauxEnProduction() {
        assertFalse(ControleConfigurationProduction.erreursMessagerie(messagerie("log", "", "email")).isEmpty());
        assertFalse(ControleConfigurationProduction.erreursMessagerie(messagerie("whatsapp", "", "log")).isEmpty());
        assertFalse(ControleConfigurationProduction.erreursMessagerie(messagerie("whatsapp", "log", "aucun")).isEmpty());
    }

    @Test
    void sansCanalTelephoneAucunCodeNePeutPartir() {
        assertFalse(ControleConfigurationProduction.erreursMessagerie(messagerie("aucun", "", "aucun")).isEmpty());
    }

    @Test
    void whatsAppAvecSecoursSmsEtSansEmailEstAccepte() {
        assertTrue(ControleConfigurationProduction.erreursMessagerie(messagerie("whatsapp", "sms", "aucun")).isEmpty());
        assertTrue(ControleConfigurationProduction.erreursMessagerie(messagerie("sms", "", "email")).isEmpty());
    }

    @Test
    void lesIdentifiantsRootSontRefuses() {
        assertTrue(ControleConfigurationProduction.estInterdit("root", "secret"));
        assertTrue(ControleConfigurationProduction.estInterdit("app", "root"));
        assertTrue(ControleConfigurationProduction.estInterdit("app", ""));
        assertFalse(ControleConfigurationProduction.estInterdit("malicompetences", "Un-Vrai-Secret"));
    }
}
