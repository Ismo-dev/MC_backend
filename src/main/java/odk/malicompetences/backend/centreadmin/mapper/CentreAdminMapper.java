package odk.malicompetences.backend.centreadmin.mapper;

import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centreadmin.dto.CentreAdminCentreResponse;
import odk.malicompetences.backend.centreadmin.dto.CitoyenCandidatEvaluateurResponse;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import org.springframework.stereotype.Component;

@Component
public class CentreAdminMapper {

    public CentreAdminCentreResponse centre(Centre c) {
        return new CentreAdminCentreResponse(c.getId(), c.getNom(), c.getDescription(), c.getAdresse(), c.getTelephone());
    }

    public CitoyenCandidatEvaluateurResponse candidat(Citoyen c) {
        return new CitoyenCandidatEvaluateurResponse(c.getId(), c.getNom(), c.getPrenom());
    }
}
