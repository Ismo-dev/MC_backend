package odk.malicompetences.backend.citoyen.mapper;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.dto.CitoyenResponse;

import org.springframework.stereotype.Component;

@Component
public class CitoyenMapper {

    public CitoyenResponse toResponse(Citoyen citoyen) {
        return new CitoyenResponse(
                citoyen.getId(),
                citoyen.getCodePasseport(),
                citoyen.getNom(),
                citoyen.getPrenom(),
                citoyen.getSexe() != null ? citoyen.getSexe().name() : null,
                citoyen.getPhotoUrl(),
                citoyen.getDisponibilite(),
                citoyen.getCommune() != null ? citoyen.getCommune().getId() : null,
                citoyen.getQuartierVillage() != null ? citoyen.getQuartierVillage().getId() : null,
                citoyen.getQuartierVillage() != null ? citoyen.getQuartierVillage().getNom() : null,
                citoyen.getPaysResidence(),
                citoyen.estDiaspora(),
                citoyen.getTerritoireOrigine() != null ? citoyen.getTerritoireOrigine().getId() : null,
                citoyen.getTerritoireOrigine() != null ? citoyen.getTerritoireOrigine().getNom() : null,
                citoyen.getTerritoireIntervention() != null ? citoyen.getTerritoireIntervention().getId() : null,
                citoyen.getTerritoireIntervention() != null ? citoyen.getTerritoireIntervention().getNom() : null,
                citoyen.isPrestationsLocales()
        );
    }
}