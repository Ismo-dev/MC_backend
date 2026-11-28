package odk.malicompetences.backend.competence.mapper;

import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.dto.CompetenceResponse;
import odk.malicompetences.backend.competence.entity.Metier;

import org.springframework.stereotype.Component;

@Component
public class CompetenceMapper {

    public CompetenceResponse toResponse(Competence competence) {
        Metier metier = competence.getMetier();
        return new CompetenceResponse(
                competence.getId(),
                competence.getNom(),
                competence.getDescription(),
                metier != null ? metier.getNom() : null,
                metier != null && metier.getBrancheActivite() != null ? metier.getBrancheActivite().getNom() : null,
                competence.getParcoursAutorises()
        );
    }
}
