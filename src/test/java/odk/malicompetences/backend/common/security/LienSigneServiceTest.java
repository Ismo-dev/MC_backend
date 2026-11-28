package odk.malicompetences.backend.common.security;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LienSigneServiceTest {

    private static final String BASE = "/api/v1/medias-signes/";
    private static final String CLE = "une-cle-de-test-suffisamment-longue-123";

    private static Map<String, String> parametres(String url) {
        Map<String, String> p = new HashMap<>();
        for (String paire : URI.create("http://x" + url).getQuery().split("&")) {
            String[] kv = paire.split("=", 2);
            p.put(kv[0], kv[1]);
        }
        return p;
    }

    @Test
    void unLienSigneEstValidePourSaRessourceJusquASonEcheance() {
        Clock maintenant = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC);
        LienSigneService service = new LienSigneService(CLE, Duration.ofMinutes(10), maintenant);
        var lien = service.signer(BASE, "preuve.pdf");
        var p = parametres(lien.url());
        long expire = Long.parseLong(p.get("expire"));

        assertTrue(lien.url().startsWith(BASE + "preuve.pdf?"));
        assertTrue(service.valide(BASE, "preuve.pdf", expire, p.get("signature")));
        assertFalse(service.valide(BASE, "autre.pdf", expire, p.get("signature")), "le lien ne sert qu'à ce fichier");
        assertFalse(service.valide(BASE, "preuve.pdf", expire + 3600, p.get("signature")), "l'échéance ne se prolonge pas");
        assertFalse(service.valide(BASE, "preuve.pdf", expire, p.get("signature") + "x"));

        LienSigneService plusTard = new LienSigneService(CLE, Duration.ofMinutes(10),
                Clock.fixed(Instant.parse("2026-11-24T10:11:00Z"), ZoneOffset.UTC));
        assertFalse(plusTard.valide(BASE, "preuve.pdf", expire, p.get("signature")), "lien expiré");
    }

    @Test
    void uneAutreCleNeValidePasLeLien() {
        Clock maintenant = Clock.systemUTC();
        var lien = new LienSigneService(CLE, Duration.ofMinutes(10), maintenant).signer(BASE, "a.jpg");
        var p = parametres(lien.url());
        assertFalse(new LienSigneService(CLE + "-autre", Duration.ofMinutes(10), maintenant)
                .valide(BASE, "a.jpg", Long.parseLong(p.get("expire")), p.get("signature")));
    }

    @Test
    void uneCleTropCourteEmpecheLeDemarrage() {
        assertThrows(IllegalStateException.class, () -> new LienSigneService("courte", Duration.ofMinutes(10), Clock.systemUTC()));
    }
}
