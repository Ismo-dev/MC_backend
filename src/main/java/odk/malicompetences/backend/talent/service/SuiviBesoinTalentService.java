package odk.malicompetences.backend.talent.service;

import odk.malicompetences.backend.permission.entity.CodePermission;

import odk.malicompetences.backend.talent.entity.SuiviBesoinTalent;
import odk.malicompetences.backend.talent.mapper.SuiviBesoinTalentMapper;
import odk.malicompetences.backend.talent.repository.SuiviBesoinTalentRepository;
import odk.malicompetences.backend.talent.dto.SuiviBesoinTalentRequest;
import odk.malicompetences.backend.talent.dto.SuiviBesoinTalentResponse;

import odk.malicompetences.backend.common.security.Acces;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.repository.BesoinRepository;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class SuiviBesoinTalentService {

    private final SuiviBesoinTalentRepository SuiviBesoinTalentRepository;
    private final OrganisationRepository organisationRepository;
    private final BesoinRepository besoinRepository;
    private final CitoyenRepository citoyenRepository;
    private final SuiviBesoinTalentMapper SuiviBesoinTalentMapper;
    private final odk.malicompetences.backend.citoyen.service.ProfilCompletudeService profilCompletudeService;
    private MatchingService matching;
    private odk.malicompetences.backend.miseenrelation.service.VisibiliteContact visibilite;

    @org.springframework.beans.factory.annotation.Autowired
    void setMatching(MatchingService matching) {
        this.matching = matching;
    }

    @org.springframework.beans.factory.annotation.Autowired
    void setVisibilite(odk.malicompetences.backend.miseenrelation.service.VisibiliteContact visibilite) {
        this.visibilite = visibilite;
    }

    /** Score de correspondance recalculé par le serveur (v2.0 §4.5, barème D3). */
    private void calculerScore(SuiviBesoinTalent suivi) {
        ScoreCorrespondance.Detail d = matching.score(suivi.getBesoin(), suivi.getCitoyen());
        suivi.setScoreCorrespondance(java.math.BigDecimal.valueOf(d.total()));
        suivi.setDetailsCorrespondance(d.json());
    }

    /**
     * Réponse vue par l'organisation : le nom du talent est remplacé par un pseudonyme tant qu'il n'a pas accepté une
     * demande de mise en relation de cette organisation. L'administration et le talent lui-même voient le nom.
     */
    private SuiviBesoinTalentResponse reponsePourOrganisation(SuiviBesoinTalent suivi) {
        SuiviBesoinTalentResponse r = SuiviBesoinTalentMapper.toResponse(suivi);
        if (Acces.estAdministrateur() || visibilite.contactAccepte(r.organisationId(), r.citoyenId())) {
            return r;
        }
        return new SuiviBesoinTalentResponse(r.id(), r.organisationId(), r.besoinId(), r.besoinTitre(),
                r.citoyenId(), odk.malicompetences.backend.miseenrelation.service.VisibiliteContact.pseudo(r.citoyenId()),
                r.statut(), r.scoreCorrespondance(), r.detailsCorrespondance(), r.noteInterne(),
                r.dateCreation(), r.dateMiseAJour());
    }

    public SuiviBesoinTalentService(
            SuiviBesoinTalentRepository SuiviBesoinTalentRepository,
            OrganisationRepository organisationRepository,
            BesoinRepository besoinRepository,
            CitoyenRepository citoyenRepository,
            SuiviBesoinTalentMapper SuiviBesoinTalentMapper,
            odk.malicompetences.backend.citoyen.service.ProfilCompletudeService profilCompletudeService
    ) {
        this.SuiviBesoinTalentRepository = SuiviBesoinTalentRepository;
        this.organisationRepository = organisationRepository;
        this.besoinRepository = besoinRepository;
        this.citoyenRepository = citoyenRepository;
        this.SuiviBesoinTalentMapper = SuiviBesoinTalentMapper;
        this.profilCompletudeService = profilCompletudeService;
    }

    public SuiviBesoinTalentResponse creerSuivi(SuiviBesoinTalentRequest request) {
        Acces.exigerProprietaire(request.organisationId(), CodePermission.NEED_CREATE_MANAGE);
        Organisation org = organisationRepository.findById(request.organisationId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Organisation non trouvée"));
        Besoin besoin = besoinRepository.findById(request.besoinId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Besoin non trouvé"));
        Citoyen citoyen = citoyenRepository.findById(request.citoyenId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Citoyen non trouvé"));
        profilCompletudeService.exigerVisible(citoyen);

        if (!besoin.getOrganisation().getId().equals(org.getId())) {
            throw new IllegalArgumentException("Le besoin n'appartient pas à cette organisation");
        }

        SuiviBesoinTalent suivi = SuiviBesoinTalentMapper.toEntity(request, org, besoin, citoyen);
        calculerScore(suivi);
        return reponsePourOrganisation(SuiviBesoinTalentRepository.save(suivi));
    }

    @Transactional(readOnly = true)
    public SuiviBesoinTalentResponse trouverParId(UUID id) {
        SuiviBesoinTalent suivi = SuiviBesoinTalentRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Suivi de talent non trouvé"));
        if (!Acces.estAdministrateur()) {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            boolean organisationAutorisee = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ORGANISATION")) && suivi.getOrganisation().getId().toString().equals(auth.getName());
            boolean citoyenAutorise = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CITOYEN")) && suivi.getCitoyen().getId().toString().equals(auth.getName());
            if (!organisationAutorisee && !citoyenAutorise) throw new org.springframework.security.access.AccessDeniedException("Accès refusé");
            if (citoyenAutorise && !organisationAutorisee) {
                // La note interne appartient à l'organisation : elle n'est jamais montrée au citoyen.
                SuiviBesoinTalentResponse r = SuiviBesoinTalentMapper.toResponse(suivi);
                return new SuiviBesoinTalentResponse(r.id(), r.organisationId(), r.besoinId(), r.besoinTitre(),
                        r.citoyenId(), r.citoyenNomComplet(), r.statut(), r.scoreCorrespondance(),
                        r.detailsCorrespondance(), null, r.dateCreation(), r.dateMiseAJour());
            }
        }
        return reponsePourOrganisation(suivi);
    }

    @Transactional(readOnly = true)
    public List<SuiviBesoinTalentResponse> listerParBesoin(UUID besoinId) {
        Besoin besoin = besoinRepository.findById(besoinId)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Besoin non trouvé"));
        if (!Acces.estAdministrateur()) {
            Acces.exigerProprietaire(besoin.getOrganisation().getId(), CodePermission.NEED_CREATE_MANAGE);
        }
        return SuiviBesoinTalentRepository.findByBesoinId(besoinId).stream()
                .map(this::reponsePourOrganisation)
                .collect(Collectors.toList());
    }

    public SuiviBesoinTalentResponse modifierSuivi(UUID id, SuiviBesoinTalentRequest request) {
        SuiviBesoinTalent suivi = SuiviBesoinTalentRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Suivi de talent non trouvé"));

        Acces.exigerProprietaire(suivi.getOrganisation().getId(), CodePermission.NEED_CREATE_MANAGE);
        SuiviBesoinTalentMapper.updateEntity(request, suivi);
        calculerScore(suivi);
        return reponsePourOrganisation(SuiviBesoinTalentRepository.save(suivi));
    }

    public void supprimerSuivi(UUID id) {
        if (!SuiviBesoinTalentRepository.existsById(id)) {
            throw new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Suivi de talent non trouvé");
        }
        SuiviBesoinTalent suivi = SuiviBesoinTalentRepository.findById(id).orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Suivi de talent non trouvé"));
        Acces.exigerProprietaire(suivi.getOrganisation().getId(), CodePermission.NEED_CREATE_MANAGE);
        SuiviBesoinTalentRepository.delete(suivi);
    }


}