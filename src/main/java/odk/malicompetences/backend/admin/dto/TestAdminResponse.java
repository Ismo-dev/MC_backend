package odk.malicompetences.backend.admin.dto;

import java.util.List;
import java.util.UUID;

public record TestAdminResponse(
        UUID id, UUID competenceId, String titre, String description, String statut,
        List<QuestionAdminResponse> questions, int dureeMinutes, Integer nombreQuestions
) {}
