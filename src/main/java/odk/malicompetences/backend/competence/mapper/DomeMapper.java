package odk.malicompetences.backend.competence.mapper;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import odk.malicompetences.backend.competence.dto.DomeDtos.*;
import odk.malicompetences.backend.competence.dto.DomeDtos.Etape;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.*;
import odk.malicompetences.backend.competence.dto.MetierResume;
import odk.malicompetences.backend.competence.dto.SecteurActiviteResume;
import odk.malicompetences.backend.competence.entity.BrancheActivite;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.entity.FicheMetier;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.entity.ParcoursCompetence;

/** Conversions entités → DTO. */
public final class DomeMapper {

    private DomeMapper() {
    }

    public static NoeudDome noeudDome(DomeNode n) {
        List<Etape> chemin = new java.util.ArrayList<>();
        for (int niveau = 1; niveau < n.niveauDome(); niveau++) {
            DomeNode a = n.ancetre(niveau);
            if (a != null) chemin.add(new Etape(a.getId(), a.niveauDome(), a.getNom()));
        }
        DomeNode parent = n.ancetre(n.niveauDome() - 1);
        return new NoeudDome(n.getId(), n.niveauDome(), n.getCode(), n.getNom(), n.getDescription(),
                parent == null ? null : parent.getId(), n instanceof Competence,
                n instanceof Competence c ? c.getParcoursAutorises() : null, chemin);
    }

    public static FicheMetierResponse ficheMetierResponse(Metier m, FicheMetier f) {
        List<Etape> rattachement = new ArrayList<>();
        for (int niveau = 1; niveau < 4; niveau++) {
            DomeNode a = m.ancetre(niveau);
            if (a != null) rattachement.add(new Etape(a.getId(), a.niveauDome(), a.getNom()));
        }
        return new FicheMetierResponse(m.getId(), m.getCode(), m.getNom(), rattachement,
                f.getCodeRoame(), f.getDifferentesAppellations(), f.getANePasConfondre(),
                f.getDefinition(), f.getConditionsGeneralesExercice(), f.getConditionsAccesMetier(),
                f.getSavoir(), f.getTachesPrincipales(), f.getCompetencesAssociees(), f.getCapacitesLieesEmploi(),
                f.getActivitesSpecifiques(), f.getLieuxExercice(), f.getConditionsParticulieresTravail(),
                f.getMoyensExercice(), f.isPubliee(), f.getModifieeLe());
    }

    public static MetierResume metierResume(Metier m) {
        var branche = m.getBrancheActivite();
        return new MetierResume(m.getId(), branche == null ? null : branche.getId(),
                branche == null ? null : branche.getNom(), m.getNom(), m.getDescription());
    }

    public static SecteurActiviteResume secteurActiviteResume(BrancheActivite s) {
        return new SecteurActiviteResume(s.getId(), s.getNom(), s.getDescription());
    }
}
