package odk.malicompetences.backend.common.idempotence;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Set;

/**
 * Idempotence des requêtes critiques (cahier des charges v2.0, §5) pour les connexions mobiles instables : une
 * requête d'écriture renvoyée avec le même en-tête {@code Idempotency-Key} n'est exécutée qu'une fois ; les envois
 * suivants reçoivent la réponse mémorisée (en-tête {@code Idempotent-Replayed: true}).
 * <ul>
 *   <li>Même clé, autre requête (méthode, chemin ou corps différents) : 422.</li>
 *   <li>Même clé alors que la première est encore en cours : 409.</li>
 *   <li>Seules les réponses 2xx sont mémorisées (une erreur peut être retentée avec la même clé), 24 h.</li>
 *   <li>Sans l'en-tête, rien ne change.</li>
 * </ul>
 * Placé après la sécurité : une clé ne vaut que pour le compte qui l'a envoyée.
 */
public class IdempotenceFilter extends OncePerRequestFilter {

    public static final String ENTETE = "Idempotency-Key";
    public static final String ENTETE_REJOUE = "Idempotent-Replayed";
    private static final Set<String> METHODES = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final long ABANDON_MINUTES = 5;

    private final RequeteIdempotenteRepository repository;

    public IdempotenceFilter(RequeteIdempotenteRepository repository) {
        this.repository = repository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getHeader(ENTETE) == null || !METHODES.contains(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cle = request.getHeader(ENTETE).trim();
        if (cle.isEmpty() || cle.length() > 100) {
            erreur(response, 400, "L'en-tête Idempotency-Key doit contenir 1 à 100 caractères.");
            return;
        }
        boolean multipart = request.getContentType() != null && request.getContentType().toLowerCase().startsWith("multipart/");
        // Un envoi de fichier (multipart) est lu par le conteneur : son empreinte se limite à sa taille déclarée.
        byte[] corps = multipart ? null : request.getInputStream().readAllBytes();
        HttpServletRequest requete = multipart ? request : new CorpsRelu(request, corps);
        String empreinte = sha256(request.getMethod() + " " + request.getRequestURI() + "?" + request.getQueryString() + "\n"
                + (multipart ? "multipart:" + request.getContentLengthLong() : new String(corps, StandardCharsets.UTF_8)));
        String id = sha256(portee() + ":" + cle);

        Optional<RequeteIdempotente> existante = repository.findById(id);
        if (existante.isPresent()) {
            RequeteIdempotente r = existante.get();
            if (!r.getEmpreinte().equals(empreinte)) {
                erreur(response, 422, "Cette clé d'idempotence a déjà servi pour une autre requête.");
                return;
            }
            if (r.getStatutHttp() != null) {
                rejouer(r, response);
                return;
            }
            if (r.getCreeLe().isAfter(LocalDateTime.now().minusMinutes(ABANDON_MINUTES))) {
                erreur(response, 409, "Cette requête est déjà en cours de traitement.");
                return;
            }
            repository.delete(r);   // première tentative abandonnée (arrêt du serveur…) : on reprend
        }

        RequeteIdempotente reservation = new RequeteIdempotente();
        reservation.setId(id);
        reservation.setMethode(request.getMethod());
        reservation.setChemin(request.getRequestURI().length() > 255 ? request.getRequestURI().substring(0, 255) : request.getRequestURI());
        reservation.setEmpreinte(empreinte);
        reservation.setCreeLe(LocalDateTime.now());
        try {
            repository.saveAndFlush(reservation);
        } catch (DataIntegrityViolationException concurrente) {
            erreur(response, 409, "Cette requête est déjà en cours de traitement.");
            return;
        }

        ContentCachingResponseWrapper capture = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(requete, capture);
        } finally {
            int statut = capture.getStatus();
            if (statut >= 200 && statut < 300) {
                reservation.setStatutHttp(statut);
                reservation.setTypeContenu(capture.getContentType());
                reservation.setReponse(new String(capture.getContentAsByteArray(), StandardCharsets.UTF_8));
                repository.save(reservation);
            } else {
                repository.deleteById(id);
            }
            capture.copyBodyToResponse();
        }
    }

    private static void rejouer(RequeteIdempotente r, HttpServletResponse response) throws IOException {
        response.setStatus(r.getStatutHttp());
        response.setHeader(ENTETE_REJOUE, "true");
        if (r.getTypeContenu() != null) {
            response.setContentType(r.getTypeContenu());
        }
        if (r.getReponse() != null && !r.getReponse().isEmpty()) {
            response.getOutputStream().write(r.getReponse().getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String portee() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a == null || a instanceof AnonymousAuthenticationToken || a.getName() == null ? "anonyme" : a.getName();
    }

    private static void erreur(HttpServletResponse response, int statut, String message) throws IOException {
        response.setStatus(statut);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":" + statut + ",\"message\":\"" + message.replace("\"", "\\\"") + "\"}");
    }

    static String sha256(String valeur) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(valeur.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Requête dont le corps, déjà lu pour l'empreinte, est relu par l'application. */
    static final class CorpsRelu extends HttpServletRequestWrapper {
        private final byte[] corps;

        CorpsRelu(HttpServletRequest request, byte[] corps) {
            super(request);
            this.corps = corps;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream flux = new ByteArrayInputStream(corps);
            return new ServletInputStream() {
                @Override public int read() { return flux.read(); }
                @Override public int read(byte[] b, int off, int len) { return flux.read(b, off, len); }
                @Override public boolean isFinished() { return flux.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) { throw new UnsupportedOperationException(); }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
