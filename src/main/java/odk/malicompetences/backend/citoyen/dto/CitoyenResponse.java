package odk.malicompetences.backend.citoyen.dto;

import odk.malicompetences.backend.citoyen.entity.Disponibilite;

import java.util.UUID;

public record CitoyenResponse(
        UUID id,
        String codePasseport,
        String nom,
        String prenom,
        String sexe,
        String photoUrl,
        Disponibilite disponibilite,
        UUID communeId,
        UUID quartierVillageId,
        String quartierVillageNom,
        /** Pays de résidence (ISO alpha-2) ; null = Mali. */
        String paysResidence,
        boolean diaspora,
        UUID territoireOrigineId,
        String territoireOrigineNom,
        UUID territoireInterventionId,
        String territoireInterventionNom,
        /** « Disponible pour prestations locales » (recherche de proximité). */
        boolean prestationsLocales
) {
}