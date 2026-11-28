package odk.malicompetences.backend.organisation.dto;

import odk.malicompetences.backend.organisation.entity.OrganisationDocument;
import odk.malicompetences.backend.organisation.entity.StatutDocumentOrganisation;
import odk.malicompetences.backend.organisation.entity.TypeDocumentOrganisation;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrganisationDocumentResponse(
        UUID id,
        UUID organisationId,
        TypeDocumentOrganisation typeDocument,
        String typeDocumentLibelle,
        String nomFichier,
        String typeContenu,
        Long tailleOctets,
        StatutDocumentOrganisation statut,
        String commentaire,
        LocalDateTime dateDepot
) {
}
