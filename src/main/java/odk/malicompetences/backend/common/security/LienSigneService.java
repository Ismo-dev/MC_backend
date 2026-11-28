package odk.malicompetences.backend.common.security;

import odk.malicompetences.backend.common.dto.LienSigne;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * URL signées temporaires (cahier des charges v2.0, §5 : « stockage des justificatifs dans un espace privé
 * accessible uniquement via URL signées temporaires »). La signature HMAC-SHA256 porte sur la ressource et
 * l'échéance : un lien ne sert qu'à ce fichier, jusqu'à cette heure. Clé : {@code MEDIA_SIGNATURE_SECRET}
 * (32 octets au moins, obligatoire en production) ; sans clé en développement, une clé aléatoire est tirée au
 * démarrage (les liens en cours deviennent alors invalides au redémarrage).
 */
@Service
public class LienSigneService {

    private static final Logger log = LoggerFactory.getLogger(LienSigneService.class);

    private final byte[] cle;
    private final Duration validite;
    private final Clock horloge;

    @org.springframework.beans.factory.annotation.Autowired
    public LienSigneService(@Value("${app.media.signature-secret:}") String secret,
                            @Value("${app.media.lien-validite-minutes:10}") long validiteMinutes) {
        this(secret, Duration.ofMinutes(validiteMinutes), Clock.systemUTC());
    }

    LienSigneService(String secret, Duration validite, Clock horloge) {
        if (secret == null || secret.isBlank()) {
            byte[] aleatoire = new byte[32];
            new SecureRandom().nextBytes(aleatoire);
            this.cle = aleatoire;
            log.warn("MEDIA_SIGNATURE_SECRET non défini : clé aléatoire (les liens signés expirent au redémarrage).");
        } else if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("MEDIA_SIGNATURE_SECRET doit contenir au moins 32 caractères.");
        } else {
            this.cle = secret.getBytes(StandardCharsets.UTF_8);
        }
        this.validite = validite;
        this.horloge = horloge;
    }

    /**
     * Lien signé vers une ressource. {@code base} = chemin public de service (ex. « /api/v1/medias-signes/ »),
     * {@code ressource} = identifiant signé et ajouté au chemin (nom de fichier ou id de document).
     */
    public LienSigne signer(String base, String ressource) {
        Instant expireLe = horloge.instant().plus(validite);
        long expire = expireLe.getEpochSecond();
        return new LienSigne(base + ressource + "?expire=" + expire + "&signature=" + signature(base + ressource, expire), expireLe);
    }

    /** Vrai si la signature correspond à cette ressource et que le lien n'a pas expiré. */
    public boolean valide(String base, String ressource, long expire, String signature) {
        if (signature == null || expire < horloge.instant().getEpochSecond()) {
            return false;
        }
        byte[] attendue = signature(base + ressource, expire).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(attendue, signature.getBytes(StandardCharsets.US_ASCII));
    }

    /** Secondes restantes avant l'échéance (pour l'en-tête de cache). */
    public long secondesRestantes(long expire) {
        return Math.max(0, expire - horloge.instant().getEpochSecond());
    }

    private String signature(String chemin, long expire) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(cle, "HmacSHA256"));
            byte[] hmac = mac.doFinal((chemin + "|" + expire).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hmac);
        } catch (Exception e) {
            throw new IllegalStateException("Signature impossible", e);
        }
    }
}
