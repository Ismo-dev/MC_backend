package odk.malicompetences.backend.testnumerique.dto;

import odk.malicompetences.backend.testnumerique.entity.StatutSession;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Session de QCM telle que vue par le candidat : uniquement les questions tirées pour lui, jamais
 * l'indication des bonnes réponses. {@code echeance} : heure limite de remise (heure du serveur).
 */
public record SessionTestResponse(UUID id, UUID testId, String titre, StatutSession statut,
                                  LocalDateTime debut, LocalDateTime echeance, int dureeMinutes,
                                  List<QuestionSession> questions) {

    public record QuestionSession(UUID id, String texte, TypeQuestion type, List<PropositionPubliqueResponse> propositions) {
    }
}
