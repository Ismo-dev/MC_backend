package odk.malicompetences.backend.validation.mapper;

import odk.malicompetences.backend.validation.dto.ValidationLogResponse;
import odk.malicompetences.backend.validation.entity.ValidationLog;
import org.springframework.stereotype.Component;

@Component
public class ValidationLogMapper {

    public ValidationLogResponse entree(ValidationLog l) {
        return new ValidationLogResponse(l.getId(), l.getCitoyenCompetenceId(), l.getValidationId(), l.getAction(),
                l.getMethode(), l.getEtatAvant(), l.getEtatApres(), l.getAuteurId(), l.getMotif(), l.getCreeLe());
    }
}
