package odk.malicompetences.backend.preuve.mapper;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.UUID;
import odk.malicompetences.backend.preuve.dto.CitoyenPreuveResponse;
import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.entity.TypePreuve;
import odk.malicompetences.backend.validation.entity.StatutValidation;

import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.dto.PreuveRequest;
import odk.malicompetences.backend.preuve.dto.PreuveResponse;

import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class PreuveMapper {

    public Preuve toEntity(PreuveRequest request, CitoyenCompetence citoyenCompetence) {
        if (request == null) return null;

        Preuve preuve = new Preuve();
        preuve.setCitoyenCompetence(citoyenCompetence);
        preuve.setType(request.type());
        preuve.setTitre(request.titre());
        preuve.setDescription(request.description());
        preuve.setFichierUrl(request.fichierUrl());
        preuve.setDateDepot(LocalDateTime.now());

        return preuve;
    }

    public void updateEntity(PreuveRequest request, Preuve preuve) {
        if (request != null && preuve != null) {
            preuve.setType(request.type());
            preuve.setTitre(request.titre());
            preuve.setDescription(request.description());
            preuve.setFichierUrl(request.fichierUrl());
        }
    }

    public PreuveResponse toResponse(Preuve preuve) {
        if (preuve == null) return null;

        UUID citoyenCompetenceId = preuve.getCitoyenCompetence() != null ? preuve.getCitoyenCompetence().getId() : null;

        return new PreuveResponse(
                preuve.getId(),
                citoyenCompetenceId,
                preuve.getType(),
                preuve.getTitre(),
                preuve.getDescription(),
                preuve.getFichierUrl(),
                preuve.getDateDepot()
        );
    }

    public static CitoyenPreuveResponse citoyenPreuveResponse(Preuve preuve) {
        StatutValidation statut = preuve.getValidations().stream()
                .max(Comparator.comparing(
                        validation -> validation.getDateDemande() == null
                                ? LocalDateTime.MIN : validation.getDateDemande()
                ))
                .map(validation -> validation.getStatut())
                .orElse(null);
        String url = preuve.getFichierUrl();
        String fileName = url == null ? null : url.substring(url.lastIndexOf('/') + 1);
        return new CitoyenPreuveResponse(
                preuve.getId(),
                preuve.getType(),
                preuve.getCitoyenCompetence().getId(),
                preuve.getCitoyenCompetence().getCompetence().getNom(),
                preuve.getDateDepot(),
                fileName,
                url,
                statut
        );
    }
}
