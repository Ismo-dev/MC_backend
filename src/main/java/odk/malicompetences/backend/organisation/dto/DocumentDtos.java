package odk.malicompetences.backend.organisation.dto;

import odk.malicompetences.backend.organisation.entity.TypeDocumentOrganisation;
import odk.malicompetences.backend.organisation.entity.TypeOrganisation;

import java.util.List;

/** Pièces justificatives des organisations. */
public final class DocumentDtos {

    private DocumentDtos() {
    }

    public record TypeDocument(TypeDocumentOrganisation code, String libelle) {}

    public record ExigenceType(TypeOrganisation code, String libelle, List<TypeDocument> obligatoires,
                               List<TypeDocument> conseillees) {}

    /** Contenu d'un justificatif à servir. */
    public record Fichier(String nom, String typeContenu, byte[] contenu) {}

    /** Justificatif servi par lien signé, avec la durée de cache restante. */
    public record FichierSigne(Fichier fichier, long secondesRestantes) {}
}
