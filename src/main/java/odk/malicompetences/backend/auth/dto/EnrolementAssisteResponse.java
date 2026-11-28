package odk.malicompetences.backend.auth.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * État d'un enrôlement assisté. {@code statut} : EN_ATTENTE_CONSENTEMENT (code envoyé au citoyen) ou ACTIF
 * (consentement donné). {@code codeEnvoyeA} : numéro masqué, pour que l'agent vérifie le bon téléphone.
 */
public record EnrolementAssisteResponse(UUID utilisateurId, String statut, String codeEnvoyeA,
                                        LocalDateTime codeExpireLe, String message) {
}
