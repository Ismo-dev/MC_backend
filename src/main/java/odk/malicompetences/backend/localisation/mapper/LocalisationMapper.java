package odk.malicompetences.backend.localisation.mapper;

import odk.malicompetences.backend.localisation.dto.LocalisationDtos.CommuneDetectee;
import odk.malicompetences.backend.territoire.entity.Commune;
import org.springframework.stereotype.Component;

@Component
public class LocalisationMapper {

    public CommuneDetectee detectee(Commune c) {
        var region = c.getRegion();
        var cercle = c.getCercle();
        return new CommuneDetectee(true, c.getId(), c.getNom(),
                region == null ? null : region.getId(), region == null ? null : region.getNom(),
                cercle == null ? null : cercle.getId(), cercle == null ? null : cercle.getNom());
    }

    public CommuneDetectee aucune() {
        return new CommuneDetectee(false, null, null, null, null, null, null);
    }
}
