package odk.malicompetences.backend.organisation.mapper;

import java.time.LocalDateTime;
import java.util.UUID;
import odk.malicompetences.backend.organisation.dto.OrganisationDocumentResponse;
import odk.malicompetences.backend.organisation.entity.OrganisationDocument;
import odk.malicompetences.backend.organisation.entity.StatutDocumentOrganisation;
import odk.malicompetences.backend.organisation.entity.TypeDocumentOrganisation;

import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.OrganisationDocument;
import odk.malicompetences.backend.organisation.repository.OrganisationDocumentRepository;
import odk.malicompetences.backend.organisation.dto.OrganisationRequest;
import odk.malicompetences.backend.organisation.dto.OrganisationResponse;
import odk.malicompetences.backend.organisation.entity.StatutDocumentOrganisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.organisation.entity.TypeDocumentOrganisation;
import odk.malicompetences.backend.organisation.entity.TypeOrganisation;

import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class OrganisationMapper {

    private final OrganisationDocumentRepository documentRepository;

    public OrganisationMapper(OrganisationDocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public Organisation toEntity(OrganisationRequest request, Utilisateur utilisateur) {
        if (request == null) return null;

        Organisation organisation = new Organisation();
        organisation.setUtilisateur(utilisateur);
        organisation.setNom(request.nom());
        organisation.setDescription(request.description());

        if (request.statut() != null) {
            organisation.setStatut(request.statut());
        } else {
            organisation.setStatut(StatutOrganisation.EN_ATTENTE);
        }

        return organisation;
    }

    public void updateEntity(OrganisationRequest request, Organisation organisation) {
        if (request != null && organisation != null) {
            if (request.nom() != null) {
                organisation.setNom(request.nom());
            }
            if (request.description() != null) {
                organisation.setDescription(request.description());
            }
            if (request.statut() != null) {
                organisation.setStatut(request.statut());
            }
        }
    }

    public OrganisationResponse toResponse(Organisation org) {
        if (org == null) return null;

        UUID utilisateurId = org.getUtilisateur() != null ? org.getUtilisateur().getId() : null;
        String utilisateurEmail = org.getUtilisateur() != null ? org.getUtilisateur().getEmail() : null;
        String telephone = org.getUtilisateur() != null ? org.getUtilisateur().getTelephone() : null;
        var commune = org.getCommune();
        var region = commune != null ? commune.getRegion() : null;

        List<OrganisationDocument> documents = org.getId() == null ? List.of()
                : documentRepository.findByOrganisationIdOrderByDateDepotDesc(org.getId());
        Set<TypeDocumentOrganisation> fournis = documents.stream()
                .filter(d -> d.getStatut() != StatutDocumentOrganisation.REJETE)
                .map(OrganisationDocument::getTypeDocument)
                .collect(Collectors.toSet());
        TypeOrganisation type = org.getTypeOrganisation();
        List<TypeDocumentOrganisation> obligatoires = type == null ? List.of() : type.getObligatoires();
        List<TypeDocumentOrganisation> conseilles = type == null ? List.of() : type.getConseillees();
        List<TypeDocumentOrganisation> manquants = obligatoires.stream().filter(d -> !fournis.contains(d)).toList();

        return new OrganisationResponse(
                org.getId(),
                utilisateurId,
                utilisateurEmail,
                org.getNom(),
                org.getDescription(),
                org.getStatut(),
                org.getMotifStatut(),
                type,
                type == null ? null : type.getLibelle(),
                org.getSigle(),
                org.getFormeJuridique(),
                org.getSecteurActivite(),
                org.getDateCreation(),
                org.getEffectif(),
                org.getNumeroRccm(),
                org.getNif(),
                org.getNumeroInps(),
                org.getNumeroRecepisse(),
                org.getNumeroAccordCadre(),
                org.getReferenceActe(),
                telephone,
                org.getAdresse(),
                commune != null ? commune.getId() : null,
                commune != null ? commune.getNom() : null,
                region != null ? region.getId() : null,
                region != null ? region.getNom() : null,
                org.getSiteWeb(),
                org.getResponsableNom(),
                org.getResponsableFonction(),
                org.getResponsableTelephone(),
                obligatoires,
                conseilles,
                manquants,
                documents.size(),
                type != null && manquants.isEmpty()
        );
    }

    public odk.malicompetences.backend.organisation.dto.DocumentDtos.ExigenceType exigence(
            odk.malicompetences.backend.organisation.entity.TypeOrganisation t) {
        return new odk.malicompetences.backend.organisation.dto.DocumentDtos.ExigenceType(t, t.getLibelle(),
                t.getObligatoires().stream().map(this::typeDocument).toList(),
                t.getConseillees().stream().map(this::typeDocument).toList());
    }

    public odk.malicompetences.backend.organisation.dto.DocumentDtos.TypeDocument typeDocument(
            odk.malicompetences.backend.organisation.entity.TypeDocumentOrganisation d) {
        return new odk.malicompetences.backend.organisation.dto.DocumentDtos.TypeDocument(d, d.getLibelle());
    }

    public static OrganisationDocumentResponse organisationDocumentResponse(OrganisationDocument d) {
        return new OrganisationDocumentResponse(d.getId(), d.getOrganisation().getId(), d.getTypeDocument(),
                d.getTypeDocument().getLibelle(), d.getNomFichier(), d.getTypeContenu(), d.getTailleOctets(),
                d.getStatut(), d.getCommentaire(), d.getDateDepot());
    }
}
