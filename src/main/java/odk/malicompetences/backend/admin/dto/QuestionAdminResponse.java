package odk.malicompetences.backend.admin.dto;

import java.util.List;
import java.util.UUID;

public record QuestionAdminResponse(
        UUID id, String libelle, String type, Integer ordre, List<PropositionAdminResponse> propositions
) {}
