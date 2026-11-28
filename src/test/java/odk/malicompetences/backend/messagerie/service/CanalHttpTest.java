package odk.malicompetences.backend.messagerie.service;

import com.sun.net.httpserver.HttpServer;
import odk.malicompetences.backend.messagerie.service.MessagerieProperties.PasserelleHttp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Connecteur HTTP générique contre une vraie passerelle simulée (serveur HTTP local). */
class CanalHttpTest {

    private HttpServer serveur;
    private final AtomicReference<String> corpsRecu = new AtomicReference<>();
    private final AtomicReference<String> enteteRecue = new AtomicReference<>();
    private final AtomicInteger statutRenvoye = new AtomicInteger(200);
    private String url;

    @BeforeEach
    void demarrer() throws IOException {
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/envoyer", echange -> {
            corpsRecu.set(new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            enteteRecue.set(echange.getRequestHeaders().getFirst("apikey"));
            byte[] reponse = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(statutRenvoye.get(), reponse.length);
            echange.getResponseBody().write(reponse);
            echange.close();
        });
        serveur.start();
        url = "http://127.0.0.1:" + serveur.getAddress().getPort() + "/envoyer";
    }

    @AfterEach
    void arreter() {
        serveur.stop(0);
    }

    @Test
    void leModeleDeCorpsEstRempliEtLAuthentificationEnvoyee() {
        // Modèle d'une passerelle WhatsApp open-source (forme type Evolution API).
        CanalHttp canal = new CanalHttp("whatsapp", new PasserelleHttp(url, "apikey", "secret-123",
                "{\"number\":\"{{destinataire}}\",\"text\":\"{{message}}\"}", 5000));

        canal.envoyer("+22370000000", "Code : \"123456\"\nNe le communiquez pas");

        assertEquals("{\"number\":\"+22370000000\",\"text\":\"Code : \\\"123456\\\"\\nNe le communiquez pas\"}", corpsRecu.get());
        assertEquals("secret-123", enteteRecue.get());
        assertEquals("whatsapp", canal.nom());
    }

    @Test
    void unRefusDeLaPasserelleEstUnEchecDEnvoi() {
        statutRenvoye.set(500);
        CanalHttp canal = new CanalHttp("sms", new PasserelleHttp(url, "Authorization", "", "{\"m\":\"{{message}}\"}", 5000));
        EchecEnvoiException e = assertThrows(EchecEnvoiException.class, () -> canal.envoyer("+22370000000", "x"));
        assertTrue(e.getMessage().contains("HTTP 500"));
    }

    @Test
    void unePasserelleInjoignableEstUnEchecDEnvoi() {
        serveur.stop(0);
        CanalHttp canal = new CanalHttp("sms", new PasserelleHttp(url, "Authorization", "", "{}", 2000));
        assertThrows(EchecEnvoiException.class, () -> canal.envoyer("+22370000000", "x"));
    }

    @Test
    void unCanalSansUrlEmpecheLeDemarrage() {
        assertThrows(IllegalStateException.class,
                () -> new CanalHttp("whatsapp", new PasserelleHttp("", "Authorization", "", "{}", 1000)));
    }
}
