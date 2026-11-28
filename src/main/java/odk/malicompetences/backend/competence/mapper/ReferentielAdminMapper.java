package odk.malicompetences.backend.competence.mapper;

import odk.malicompetences.backend.competence.dto.ReferentielAdminDtos.CompetenceAdminRequest;
import odk.malicompetences.backend.competence.dto.ReferentielAdminDtos.CompetenceAdminResponse;
import odk.malicompetences.backend.competence.dto.ReferentielAdminDtos.MetierResponse;
import odk.malicompetences.backend.competence.dto.ReferentielAdminDtos.SecteurResponse;
import odk.malicompetences.backend.competence.entity.BrancheActivite;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.CompetenceOperationnelle;
import odk.malicompetences.backend.competence.entity.Metier;
import org.springframework.stereotype.Component;

@Component
public class ReferentielAdminMapper {

    public SecteurResponse secteur(BrancheActivite b) {
        return new SecteurResponse(b.getId(), b.getNom(), b.getDescription());
    }

    public MetierResponse metier(Metier m) {
        BrancheActivite b = m.getBrancheActivite();
        return new MetierResponse(m.getId(), b == null ? null : b.getId(), b == null ? null : b.getNom(),
                m.getNom(), m.getDescription());
    }

    public CompetenceAdminResponse competence(Competence c) {
        BrancheActivite b = c.getBrancheActivite();
        return new CompetenceAdminResponse(c.getId(), c.getMetier().getId(), c.getMetier().getNom(),
                b == null ? null : b.getId(), b == null ? null : b.getNom(),
                c.getNom(), c.getDescription(), c.getParcoursAutorises());
    }

    /** Recopie la demande dans la compétence (nouvelle ou existante). */
    public void remplir(CompetenceOperationnelle c, CompetenceAdminRequest r, Metier metier) {
        c.setMetier(metier);
        c.setNom(r.nom().trim());
        c.setDescription(r.description());
        c.setParcoursAutorises(r.parcoursPossibles());
    }
}
