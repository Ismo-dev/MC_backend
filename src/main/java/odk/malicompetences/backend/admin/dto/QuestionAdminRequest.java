package odk.malicompetences.backend.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;

import java.util.List;

public record QuestionAdminRequest(
        @NotBlank String texte,
        @NotNull TypeQuestion type,
        @NotNull Integer ordre,
        List<@Valid PropositionAdminRequest> propositions
) {}
