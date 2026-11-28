package odk.malicompetences.backend.citoyen.dto;

import odk.malicompetences.backend.citoyen.entity.Disponibilite;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CitoyenRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères")
        String prenom,

        @Size(max = 20, message = "Le sexe ne doit pas dépasser 20 caractères")
        String sexe,

        @Size(max = 500, message = "L'URL de la photo est trop longue")
        String photoUrl,

        @NotNull(message = "La disponibilité est obligatoire")
        Disponibilite disponibilite,

        java.util.UUID communeId,

        /** Quartier ou village de la commune (facultatif ; absent = inchangé). */
        java.util.UUID quartierVillageId,

        /** Diaspora : pays de résidence ISO alpha-2 (« FR », « CI »…) ; « ML » = réside au Mali ; absent = inchangé. */
        @Size(max = 2, message = "Le pays de résidence est un code à 2 lettres (ISO 3166)") String paysResidence,

        /** Diaspora : région ou District d'origine au Mali (absent = inchangé). */
        java.util.UUID territoireOrigineId,

        /** Diaspora : région ou District où intervenir au Mali (absent = inchangé). */
        java.util.UUID territoireInterventionId,

        /** « Disponible pour prestations locales » : recherche de proximité et contact direct (absent = inchangé). */
        Boolean prestationsLocales
) {
    public CitoyenRequest(String nom, String prenom, String sexe, String photoUrl, Disponibilite disponibilite,
                          java.util.UUID communeId, java.util.UUID quartierVillageId, String paysResidence,
                          java.util.UUID territoireOrigineId, java.util.UUID territoireInterventionId) {
        this(nom, prenom, sexe, photoUrl, disponibilite, communeId, quartierVillageId, paysResidence,
                territoireOrigineId, territoireInterventionId, null);
    }

    /** Compatibilité : profil sans quartier ni informations diaspora. */
    public CitoyenRequest(String nom, String prenom, String sexe, String photoUrl, Disponibilite disponibilite,
                          java.util.UUID communeId) {
        this(nom, prenom, sexe, photoUrl, disponibilite, communeId, null, null, null, null, null);
    }

}