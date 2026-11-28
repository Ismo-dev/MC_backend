package odk.malicompetences.backend.testnumerique.dto;


import java.util.UUID;

/**
 * Proposition de réponse telle que vue par un candidat : jamais l'indication « correcte »,
 * sinon n'importe qui pourrait lire les bonnes réponses via l'API.
 */
public record PropositionPubliqueResponse(UUID id, String texte) {
}
