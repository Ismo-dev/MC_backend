package odk.malicompetences.backend.territoire.mapper;

import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;
import odk.malicompetences.backend.territoire.dto.TerritoireRequest;
import odk.malicompetences.backend.territoire.dto.TerritoireResponse;

import org.springframework.stereotype.Component;

@Component
public class TerritoireMapper {

    public Territoire toEntity(TerritoireRequest request) {
        if (request == null) return null;
        Territoire region = new Territoire();
        region.setCodeStable(request.codeStable());
        region.setNiveau(niveauPour(request.niveau(), request.codeStable(), request.nom()));
        region.setNom(request.nom());
        return region;
    }

    public void updateEntity(TerritoireRequest request, Territoire region) {
        if (request != null && region != null) {
            if (request.codeStable() != null) region.setCodeStable(request.codeStable());
            if (request.niveau() != null) region.setNiveau(request.niveau());
            region.setNom(request.nom());
        }
    }

    public TerritoireResponse toResponse(Territoire region) {
        if (region == null) return null;
        return new TerritoireResponse(
                region.getId(),
                region.getCodeStable(),
                region.getNiveau(),
                region.getNom(),
                region.getParent() == null ? null : region.getParent().getId(),
                region.getParent() == null ? null : region.getParent().getNom()
        );
    }

    private NiveauTerritoire niveauPour(NiveauTerritoire niveau, String codeStable, String nom) {
        if (niveau != null) return niveau;
        if (codeStable != null && codeStable.startsWith("ML-DIS-")) return NiveauTerritoire.DISTRICT;
        if (nom != null && nom.toLowerCase(java.util.Locale.ROOT).contains("bamako")) return NiveauTerritoire.DISTRICT;
        return NiveauTerritoire.REGION;
    }
}