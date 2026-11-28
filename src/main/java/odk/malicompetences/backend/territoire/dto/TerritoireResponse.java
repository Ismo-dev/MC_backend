package odk.malicompetences.backend.territoire.dto;

import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;

import java.util.UUID;

public record TerritoireResponse(
        UUID id,
        String codeStable,
        NiveauTerritoire niveau,
        String nom,
        UUID parentId,
        String parentNom
) {
    public TerritoireResponse(UUID id, String codeStable, NiveauTerritoire niveau, String nom) {
        this(id, codeStable, niveau, nom, null, null);
    }
}
