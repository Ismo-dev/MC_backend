package odk.malicompetences.backend.organisation.service;

import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.mapper.OrganisationMapper;
import odk.malicompetences.backend.organisation.dto.OrganisationProfilRequest;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import odk.malicompetences.backend.organisation.dto.OrganisationRequest;
import odk.malicompetences.backend.organisation.dto.OrganisationResponse;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;

import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrganisationService {

    private final OrganisationRepository organisationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final OrganisationMapper organisationMapper;
    private final odk.malicompetences.backend.territoire.repository.CommuneRepository communeRepository;

    public OrganisationService(
            OrganisationRepository organisationRepository,
            UtilisateurRepository utilisateurRepository,
            OrganisationMapper organisationMapper,
            odk.malicompetences.backend.territoire.repository.CommuneRepository communeRepository
    ) {
        this.organisationRepository = organisationRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.organisationMapper = organisationMapper;
        this.communeRepository = communeRepository;
    }

    public OrganisationResponse creerOrganisation(OrganisationRequest request) {
        Utilisateur utilisateur = utilisateurRepository.findById(request.utilisateurId())
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouvé avec l'id : " + request.utilisateurId()));
        if (utilisateur.getRole() != Role.ORGANISATION) {
            throw new IllegalArgumentException("Le compte associé doit avoir le rôle ORGANISATION");
        }
        if (organisationRepository.existsById(request.utilisateurId())) {
            throw new IllegalStateException("Le profil organisation existe déjà");
        }

        Organisation organisation = organisationMapper.toEntity(request, utilisateur);
        Organisation savedOrganisation = organisationRepository.save(organisation);
        return organisationMapper.toResponse(savedOrganisation);
    }

    @Transactional(readOnly = true)
    public OrganisationResponse trouverParId(UUID id) {
        Organisation org = organisationRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Organisation non trouvée avec l'id : " + id));
        return organisationMapper.toResponse(org);
    }

    @Transactional(readOnly = true)
    public long compterToutes() {
        return organisationRepository.count();
    }

    @Transactional(readOnly = true)
    public List<OrganisationResponse> listerToutes() {
        return organisationRepository.findAll().stream()
                .map(organisationMapper::toResponse)
                .collect(Collectors.toList());
    }

    public OrganisationResponse modifierOrganisation(UUID id, OrganisationRequest request) {
        Organisation org = organisationRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Organisation non trouvée avec l'id : " + id));

        organisationMapper.updateEntity(request, org);
        Organisation updatedOrganisation = organisationRepository.save(org);
        return organisationMapper.toResponse(updatedOrganisation);
    }

    public OrganisationResponse modifierMonProfil(UUID utilisateurId, OrganisationProfilRequest request) {
        Organisation organisation = organisationRepository.findById(utilisateurId)
                .orElseThrow(() -> new IllegalArgumentException("Profil organisation introuvable"));
        organisation.setNom(request.nom().trim());
        organisation.setDescription(request.description());
        if (request.identite() != null) {
            OrganisationRegles.verifier(request.identite());
            OrganisationRegles.appliquer(request.identite(), organisation, communeRepository);
        }
        return organisationMapper.toResponse(organisationRepository.save(organisation));
    }

    public OrganisationResponse modifierStatut(UUID id, StatutOrganisation statut) {
        return modifierStatut(id, statut, null);
    }

    public OrganisationResponse modifierStatut(UUID id, StatutOrganisation statut, String motif) {
        if (statut == null) {
            throw new IllegalArgumentException("Le statut est obligatoire.");
        }
        Organisation organisation = organisationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Organisation introuvable."));
        if ((statut == StatutOrganisation.REJETEE || statut == StatutOrganisation.SUSPENDUE)
                && (motif == null || motif.isBlank())) {
            throw new IllegalArgumentException("Un motif est obligatoire pour un rejet ou une suspension.");
        }
        organisation.setStatut(statut);
        organisation.setMotifStatut(
                (statut == StatutOrganisation.REJETEE || statut == StatutOrganisation.SUSPENDUE)
                        ? motif.trim() : null
        );
        return organisationMapper.toResponse(organisationRepository.save(organisation));
    }

    public void supprimerOrganisation(UUID id) {
        if (!organisationRepository.existsById(id)) {
            throw new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Organisation non trouvée avec l'id : " + id);
        }
        organisationRepository.deleteById(id);
    }

    /** Profil de l'organisation connectée. */
    @Transactional(readOnly = true)
    public OrganisationResponse monProfil() {
        return trouverParId(moi());
    }

    public OrganisationResponse modifierMonProfil(odk.malicompetences.backend.organisation.dto.OrganisationProfilRequest request) {
        return modifierMonProfil(moi(), request);
    }

    private static UUID moi() {
        return odk.malicompetences.backend.common.security.Acces.utilisateurId()
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("Identité de session invalide."));
    }
}
