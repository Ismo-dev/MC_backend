package odk.malicompetences.backend.contestation.mapper;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import odk.malicompetences.backend.contestation.dto.ContestationDtos.*;
import odk.malicompetences.backend.contestation.entity.Contestation;
import odk.malicompetences.backend.contestation.entity.StatutContestation;
import odk.malicompetences.backend.contestation.entity.TypeObjetContestation;
import odk.malicompetences.backend.validation.entity.StatutValidation;

/** Conversions entités → DTO. */
public final class ContestationMapper {

    private ContestationMapper() {
    }

    public static ContestationResponse contestationResponse(Contestation c) {
        var v = c.getValidation();
        var nd = c.getNouvelleDecision();
        return new ContestationResponse(
                c.getId(),
                c.getCitoyen().getId(),
                (c.getCitoyen().getPrenom() + " " + c.getCitoyen().getNom()).trim(),
                c.getTypeObjet(),
                v == null ? null : v.getId(),
                v == null ? null : v.getCitoyenCompetence().getCompetence().getNom(),
                v == null ? null : v.getStatut(),
                c.getChampConcerne(),
                c.getMotif(),
                c.getStatut(),
                c.getReponse(),
                nd == null ? null : nd.getId(),
                nd == null ? null : nd.getStatut(),
                c.getDateCreation(),
                c.getDateTraitement()
        );
    }
}
