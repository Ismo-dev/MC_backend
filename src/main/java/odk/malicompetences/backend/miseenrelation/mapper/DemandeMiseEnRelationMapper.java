package odk.malicompetences.backend.miseenrelation.mapper;

import odk.malicompetences.backend.miseenrelation.entity.DemandeMiseEnRelation;
import odk.malicompetences.backend.miseenrelation.dto.DemandeMiseEnRelationRequest;
import odk.malicompetences.backend.miseenrelation.dto.DemandeMiseEnRelationResponse;
import odk.malicompetences.backend.miseenrelation.entity.StatutContact;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.talent.entity.SuiviBesoinTalent;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.miseenrelation.service.VisibiliteContact;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID; // <--- C'est cet import qu'il manquait pour UUID

@Component
public class DemandeMiseEnRelationMapper {

    private final OrganisationRepository organisations;

    public DemandeMiseEnRelationMapper(OrganisationRepository organisations) {
        this.organisations = organisations;
    }

    public DemandeMiseEnRelation toEntity(DemandeMiseEnRelationRequest request, Utilisateur demandeur, Citoyen destinataire, SuiviBesoinTalent SuiviBesoinTalent) {
        if (request == null) {
            return null;
        }

        DemandeMiseEnRelation demande = new DemandeMiseEnRelation();
        demande.setDemandeur(demandeur);
        demande.setDestinataire(destinataire);
        demande.setSuiviBesoinTalent(SuiviBesoinTalent);
        demande.setStatut(request.statut());
        demande.setMessage(request.message());
        demande.setDateDemande(LocalDateTime.now());

        if (request.statut() != StatutContact.EN_ATTENTE) {
            demande.setDateReponse(LocalDateTime.now());
        }

        return demande;
    }

    public void updateEntityFromRequest(DemandeMiseEnRelationRequest request, DemandeMiseEnRelation demande) {
        if (request != null && demande != null) {
            if (request.statut() != null && !demande.getStatut().equals(request.statut())) {
                demande.setStatut(request.statut());
                demande.setDateReponse(LocalDateTime.now());
            }
            if (request.message() != null) {
                demande.setMessage(request.message());
            }
        }
    }

    public DemandeMiseEnRelationResponse toResponse(DemandeMiseEnRelation demande) {
        if (demande == null) {
            return null;
        }

        Utilisateur demandeur = demande.getDemandeur();
        UUID demandeurId = demandeur != null ? demandeur.getId() : null;
        // Le talent voit le nom de l'organisation qui le sollicite (sinon l'email du compte demandeur).
        String demandeurNomComplet = demandeurId == null ? null : organisations.findById(demandeurId)
                .map(Organisation::getNom).orElse(demandeur.getEmail());

        Citoyen destinataire = demande.getDestinataire();
        UUID destinataireId = destinataire != null ? destinataire.getId() : null;
        // Avant acceptation, l'organisation ne connaît du talent qu'un pseudonyme et aucune coordonnée.
        boolean identiteVisible = destinataire != null && (demande.getStatut() == StatutContact.ACCEPTEE
                || Acces.estAdministrateur()
                || Acces.utilisateurId().map(destinataireId::equals).orElse(false));
        String destinataireNomComplet = destinataire == null ? null
                : identiteVisible ? destinataire.getPrenom() + " " + destinataire.getNom()
                : VisibiliteContact.pseudo(destinataireId);
        boolean coordonnees = destinataire != null && demande.getStatut() == StatutContact.ACCEPTEE
                && destinataire.getUtilisateur() != null;
        String telephone = coordonnees ? destinataire.getUtilisateur().getTelephone() : null;
        String email = coordonnees ? destinataire.getUtilisateur().getEmail() : null;

        UUID suiviId = demande.getSuiviBesoinTalent() != null ? demande.getSuiviBesoinTalent().getId() : null;

        return new DemandeMiseEnRelationResponse(
                demande.getId(),
                demandeurId,
                demandeurNomComplet,
                destinataireId,
                destinataireNomComplet,
                suiviId,
                demande.getStatut(),
                demande.getMessage(),
                demande.getDateDemande(),
                demande.getDateReponse(),
                telephone,
                email
        );
    }
}