package odk.malicompetences.backend.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;

public record ModifierStatutOrganisationRequest(
        @NotNull StatutOrganisation statut,
        @Size(max = 2000) String motif
) {}
