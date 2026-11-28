package odk.malicompetences.backend.admin.dto;

import java.util.UUID;

public record OrganisationAdminResponse(
        UUID id, UUID utilisateurId, String email, String nom, String description, String statut, String motifStatut,
        String typeOrganisation, String typeOrganisationLibelle, String numeroRccm, String nif,
        String communeNom, String regionNom, int nombreDocuments, int nombreDocumentsManquants, boolean dossierComplet
) {}
