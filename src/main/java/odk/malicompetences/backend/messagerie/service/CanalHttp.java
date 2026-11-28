package odk.malicompetences.backend.messagerie.service;

import odk.malicompetences.backend.messagerie.service.MessagerieProperties.PasserelleHttp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Connecteur HTTP générique : un POST JSON par message vers une passerelle WhatsApp open-source, un opérateur
 * SMS ou une API d'email. Le corps vient d'un modèle de configuration ({{destinataire}}, {{message}}) : changer
 * de fournisseur ne demande que de la configuration. Réponse 2xx = remis ; sinon {@link EchecEnvoiException}.
 */
public class CanalHttp implements CanalMessagerie {

    private final String nom;
    private final PasserelleHttp passerelle;
    private final HttpClient client;

    public CanalHttp(String nom, PasserelleHttp passerelle) {
        if (passerelle == null || passerelle.url() == null || passerelle.url().isBlank()) {
            throw new IllegalStateException("Canal « " + nom + " » choisi mais app.messagerie." + nom + ".url n'est pas défini.");
        }
        this.nom = nom;
        this.passerelle = passerelle;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(passerelle.delaiMs())).build();
    }

    @Override
    public String nom() {
        return nom;
    }

    @Override
    public void envoyer(String destinataire, String message) {
        String corps = passerelle.corps()
                .replace("{{destinataire}}", json(destinataire))
                .replace("{{message}}", json(message));
        HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create(passerelle.url()))
                .timeout(Duration.ofMillis(passerelle.delaiMs()))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(corps, StandardCharsets.UTF_8));
        if (passerelle.jeton() != null && !passerelle.jeton().isBlank()) {
            requete.header(passerelle.enteteAuth(), passerelle.jeton());
        }
        HttpResponse<String> reponse;
        try {
            reponse = client.send(requete.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new EchecEnvoiException("Passerelle " + nom + " injoignable : " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EchecEnvoiException("Envoi " + nom + " interrompu", e);
        }
        if (reponse.statusCode() / 100 != 2) {
            String detail = reponse.body() == null ? "" : reponse.body();
            throw new EchecEnvoiException("Passerelle " + nom + " : HTTP " + reponse.statusCode() + " "
                    + (detail.length() > 200 ? detail.substring(0, 200) : detail));
        }
    }

    /** Échappe une valeur pour l'insérer dans une chaîne JSON du modèle. */
    static String json(String valeur) {
        if (valeur == null) return "";
        StringBuilder sb = new StringBuilder(valeur.length() + 8);
        for (char c : valeur.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.toString();
    }
}
