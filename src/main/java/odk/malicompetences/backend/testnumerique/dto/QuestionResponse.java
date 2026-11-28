package odk.malicompetences.backend.testnumerique.dto;

import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;

import java.util.UUID;

/** Question d'un test telle que renvoyée par l'API (sans le test parent ni les bonnes réponses). */
public record QuestionResponse(UUID id, String texte, TypeQuestion type, Integer ordre) {

}
