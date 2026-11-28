package odk.malicompetences.backend.centre.mapper;

import odk.malicompetences.backend.centre.dto.AgrementDtos.AgrementResponse;
import odk.malicompetences.backend.centre.dto.AgrementDtos.CompetenceRef;
import odk.malicompetences.backend.centre.dto.AgrementDtos.HabilitationResponse;
import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.entity.CentreCompetence;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.evaluateur.entity.EvaluateurCentre;
import odk.malicompetences.backend.evaluateur.entity.EvaluateurHabilitation;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class AgrementMapper {

    public CompetenceRef competence(Competence c) {
        return new CompetenceRef(c.getId(), c.getNom());
    }

    /** @param agreees agréments valables du centre */
    public AgrementResponse agrement(Centre centre, List<CentreCompetence> agreees) {
        return new AgrementResponse(centre.getId(), centre.getNom(), centre.getStatut(),
                trier(agreees.stream().map(a -> competence(a.getCompetence())).toList()));
    }

    public HabilitationResponse habilitation(EvaluateurCentre e, List<EvaluateurHabilitation> habilitations) {
        List<CompetenceRef> liste = trier(habilitations.stream().map(h -> competence(h.getCompetence())).toList());
        return new HabilitationResponse(e.getCentre().getId(), e.getCitoyen().getId(), e.isActif(),
                e.getDateFinHabilitation(), liste.isEmpty(), liste);
    }

    private static List<CompetenceRef> trier(List<CompetenceRef> liste) {
        return liste.stream().sorted(Comparator.comparing(CompetenceRef::nom)).toList();
    }
}
