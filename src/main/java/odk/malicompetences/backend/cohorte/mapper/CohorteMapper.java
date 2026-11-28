package odk.malicompetences.backend.cohorte.mapper;

import odk.malicompetences.backend.cohorte.dto.CohorteDtos.CohorteResponse;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.MembreResponse;
import odk.malicompetences.backend.cohorte.entity.Cohorte;
import odk.malicompetences.backend.cohorte.entity.CohorteMembre;
import org.springframework.stereotype.Component;

@Component
public class CohorteMapper {

    public CohorteResponse cohorte(Cohorte c) {
        return new CohorteResponse(c.getId(), c.getOrganisation().getId(), c.getOrganisation().getNom(),
                c.getCompetence().getId(), c.getCompetence().getNom(), c.getIntitule(), c.getNiveau(),
                c.getDateFormation(), c.getDateExpiration(), c.getImporteeLe(), c.getNombreLignes(),
                c.getNombreImportes(), c.getNombreNouveauxComptes(), c.getNombreErreurs());
    }

    /** Le téléphone du membre n'est montré que masqué (ex. +223•••••01). */
    public MembreResponse membre(CohorteMembre m) {
        var citoyen = m.getCitoyen();
        var compte = citoyen.getUtilisateur();
        return new MembreResponse(citoyen.getId(), citoyen.getNom(), citoyen.getPrenom(), masquer(compte.getTelephone()),
                m.getLigne(), m.isNouveauCompte(), compte.isActif(), m.getValidationId());
    }

    static String masquer(String telephone) {
        if (telephone == null || telephone.length() < 6) return "••";
        return telephone.substring(0, 4) + "•".repeat(telephone.length() - 6) + telephone.substring(telephone.length() - 2);
    }
}
