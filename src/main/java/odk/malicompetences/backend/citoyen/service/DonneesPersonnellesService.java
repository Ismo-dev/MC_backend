package odk.malicompetences.backend.citoyen.service;

import odk.malicompetences.backend.preuve.mapper.PreuveMapper;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.auth.service.RefreshTokenService;
import odk.malicompetences.backend.citoyen.dto.DonneesPersonnellesDtos.Candidature;
import odk.malicompetences.backend.citoyen.dto.DonneesPersonnellesDtos.Compte;
import odk.malicompetences.backend.citoyen.dto.DonneesPersonnellesDtos.ExportDonnees;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.entity.Disponibilite;
import odk.malicompetences.backend.citoyen.mapper.CitoyenMapper;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.mapper.CitoyenCompetenceMapper;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.experience.mapper.ExperienceMapper;
import odk.malicompetences.backend.experience.repository.ExperienceRepository;
import odk.malicompetences.backend.miseenrelation.mapper.DemandeMiseEnRelationMapper;
import odk.malicompetences.backend.miseenrelation.repository.ConsultationProfilRepository;
import odk.malicompetences.backend.miseenrelation.repository.DemandeMiseEnRelationRepository;
import odk.malicompetences.backend.notification.mapper.NotificationMapper;
import odk.malicompetences.backend.notification.repository.NotificationDestinataireRepository;
import odk.malicompetences.backend.opportunite.repository.CandidatureOpportuniteRepository;
import odk.malicompetences.backend.permission.service.PermissionService;
import odk.malicompetences.backend.portfolio.entity.MediaRealisation;
import odk.malicompetences.backend.portfolio.entity.PortfolioRealisation;
import odk.malicompetences.backend.portfolio.mapper.PortfolioRealisationMapper;
import odk.malicompetences.backend.portfolio.repository.PortfolioRealisationRepository;
import odk.malicompetences.backend.portfolio.service.PortfolioMediaStorageService;
import odk.malicompetences.backend.preuve.dto.CitoyenPreuveResponse;
import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.repository.PreuveRepository;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.validation.dto.ValidationLogResponse;
import odk.malicompetences.backend.validation.mapper.ValidationMapper;
import odk.malicompetences.backend.validation.repository.ValidationRepository;
import odk.malicompetences.backend.validation.service.JournalValidationService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Droits du citoyen sur ses données (conformité APDP, cahier des charges v2.0, §5) :
 * <ul>
 *   <li><b>accès</b> : export de tout ce que la plateforme détient sur lui ;</li>
 *   <li><b>effacement</b> : anonymisation définitive. Les lignes ne sont pas supprimées (le journal de validation
 *       est immuable et les statistiques restent justes) mais plus rien ne permet d'identifier la personne :
 *       fichiers effacés, identité et contacts remplacés, textes libres supprimés, compte fermé.</li>
 * </ul>
 */
@Service
@Transactional
public class DonneesPersonnellesService {

    private odk.malicompetences.backend.validation.mapper.ValidationLogMapper journalMapper =
            new odk.malicompetences.backend.validation.mapper.ValidationLogMapper();

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setJournalMapper(odk.malicompetences.backend.validation.mapper.ValidationLogMapper journalMapper) {
        this.journalMapper = journalMapper;
    }


    private static final SecureRandom HASARD = new SecureRandom();

    private final UtilisateurRepository utilisateurs;
    private final CitoyenRepository citoyens;
    private final CitoyenMapper citoyenMapper;
    private final CitoyenCompetenceRepository competences;
    private final CitoyenCompetenceMapper competenceMapper;
    private final ValidationRepository validations;
    private final ValidationMapper validationMapper;
    private final JournalValidationService journal;
    private final ExperienceRepository experiences;
    private final ExperienceMapper experienceMapper;
    private final PreuveRepository preuves;
    private final PortfolioRealisationRepository portfolio;
    private final PortfolioRealisationMapper portfolioMapper;
    private final CandidatureOpportuniteRepository candidatures;
    private final DemandeMiseEnRelationRepository demandes;
    private final DemandeMiseEnRelationMapper demandeMapper;
    private final ConsultationProfilRepository consultations;
    private final NotificationDestinataireRepository notifications;
    private final NotificationMapper notificationMapper;
    private final PermissionService permissions;
    private final PortfolioMediaStorageService fichiers;
    private final RefreshTokenService sessions;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService audit;

    public DonneesPersonnellesService(UtilisateurRepository utilisateurs, CitoyenRepository citoyens,
                                      CitoyenMapper citoyenMapper, CitoyenCompetenceRepository competences,
                                      CitoyenCompetenceMapper competenceMapper, ValidationRepository validations,
                                      ValidationMapper validationMapper, JournalValidationService journal,
                                      ExperienceRepository experiences, ExperienceMapper experienceMapper,
                                      PreuveRepository preuves, PortfolioRealisationRepository portfolio,
                                      PortfolioRealisationMapper portfolioMapper,
                                      CandidatureOpportuniteRepository candidatures,
                                      DemandeMiseEnRelationRepository demandes,
                                      DemandeMiseEnRelationMapper demandeMapper,
                                      ConsultationProfilRepository consultations,
                                      NotificationDestinataireRepository notifications,
                                      NotificationMapper notificationMapper, PermissionService permissions,
                                      PortfolioMediaStorageService fichiers, RefreshTokenService sessions,
                                      PasswordEncoder passwordEncoder, AuditLogService audit) {
        this.utilisateurs = utilisateurs;
        this.citoyens = citoyens;
        this.citoyenMapper = citoyenMapper;
        this.competences = competences;
        this.competenceMapper = competenceMapper;
        this.validations = validations;
        this.validationMapper = validationMapper;
        this.journal = journal;
        this.experiences = experiences;
        this.experienceMapper = experienceMapper;
        this.preuves = preuves;
        this.portfolio = portfolio;
        this.portfolioMapper = portfolioMapper;
        this.candidatures = candidatures;
        this.demandes = demandes;
        this.demandeMapper = demandeMapper;
        this.consultations = consultations;
        this.notifications = notifications;
        this.notificationMapper = notificationMapper;
        this.permissions = permissions;
        this.fichiers = fichiers;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public ExportDonnees exporter(UUID citoyenId) {
        Utilisateur u = utilisateurs.findById(citoyenId).orElseThrow(() -> new ResourceNotFoundException("Compte introuvable."));
        Citoyen c = citoyens.findById(citoyenId).orElseThrow(() -> new ResourceNotFoundException("Profil citoyen introuvable."));
        List<CitoyenCompetence> sesCompetences = competences.findByCitoyenId(citoyenId);
        List<ValidationLogResponse> trace = new ArrayList<>();
        sesCompetences.forEach(cc -> journal.historique(cc.getId()).forEach(l -> trace.add(journalMapper.entree(l))));
        Compte compte = new Compte(u.getId(), u.getTelephone(), u.getEmail(), u.getRole() == null ? null : u.getRole().name(),
                u.getDateCreation(), u.getTelephoneVerifieLe(), u.getEmailVerifieLe(), u.getConditionsAccepteesLe(),
                u.getConsentementRecueilliLe(), u.getCreePar() == null ? null : u.getCreePar().getId());
        audit.enregistrer("DONNEES_PERSONNELLES_EXPORTEES", "Utilisateur", citoyenId, "SUCCESS");
        return new ExportDonnees(LocalDateTime.now(), compte, citoyenMapper.toResponse(c),
                sesCompetences.stream().map(competenceMapper::toResponse).toList(),
                trace,
                validations.findByCitoyenCompetenceCitoyenId(citoyenId, Pageable.unpaged()).stream().map(validationMapper::toResponse).toList(),
                experiences.findByCitoyenId(citoyenId).stream().map(experienceMapper::toResponse).toList(),
                preuves.findByCitoyenCompetenceCitoyenId(citoyenId).stream().map(PreuveMapper::citoyenPreuveResponse).toList(),
                portfolio.findByCitoyenId(citoyenId).stream().map(portfolioMapper::toResponse).toList(),
                candidatures.findByCitoyenIdOrderByDateCandidatureDesc(citoyenId).stream()
                        .map(k -> new Candidature(k.getOpportunite().getId(), k.getOpportunite().getTitre(),
                                k.getStatut() == null ? null : k.getStatut().name(), k.getDateCandidature(), k.getMessage()))
                        .toList(),
                demandes.findByDestinataire_IdOrderByDateDemandeDesc(citoyenId).stream().map(demandeMapper::toResponse).toList(),
                consultations.findByCitoyenIdOrderByDateConsultationDesc(citoyenId).stream()
                        .map(k -> odk.malicompetences.backend.citoyen.dto.DonneesPersonnellesDtos.consultation(
                                k.getUtilisateur().getId(), k.getDateConsultation()))
                        .toList(),
                notifications.findByUtilisateurIdOrderByDateReceptionDesc(citoyenId).stream().map(notificationMapper::toResponse).toList(),
                permissions.effectives(u).stream().map(p -> p.code()).sorted().toList());
    }

    /** Effacement définitif par anonymisation ; exige le mot de passe. */
    public void anonymiser(UUID citoyenId, String motDePasse) {
        Utilisateur u = utilisateurs.findById(citoyenId).orElseThrow(() -> new ResourceNotFoundException("Compte introuvable."));
        if (motDePasse == null || !passwordEncoder.matches(motDePasse, u.getPasswordHash())) {
            throw new IllegalArgumentException("Mot de passe incorrect.");
        }
        Citoyen c = citoyens.findById(citoyenId).orElseThrow(() -> new ResourceNotFoundException("Profil citoyen introuvable."));

        // Fichiers : photo, preuves, réalisations.
        fichiers.delete(c.getPhotoUrl());
        for (Preuve p : preuves.findByCitoyenCompetenceCitoyenId(citoyenId)) {
            fichiers.delete(p.getFichierUrl());
            p.setFichierUrl(null);
            p.setTitre("Preuve supprimée");
            p.setDescription(null);
            preuves.save(p);
        }
        for (PortfolioRealisation r : portfolio.findByCitoyenId(citoyenId)) {
            r.getMedias().stream().map(MediaRealisation::getUrl).forEach(fichiers::delete);
            portfolio.delete(r);
        }
        experiences.deleteAll(experiences.findByCitoyenId(citoyenId));
        candidatures.findByCitoyenIdOrderByDateCandidatureDesc(citoyenId).forEach(k -> {
            k.setMessage(null);
            candidatures.save(k);
        });

        // Identité : plus rien d'identifiant. Les compétences restent, anonymes, pour les statistiques.
        c.setNom("Compte");
        c.setPrenom("supprimé");
        c.setSexe(null);
        c.setPhotoUrl(null);
        c.definirCommuneReference(null, null);
        c.setDisponibilite(Disponibilite.NON_DISPONIBLE);
        c.setGpsConsenti(false);
        c.setGpsConsentiLe(null);
        citoyens.save(c);

        u.setTelephone("supprime-" + HexFormat.of().formatHex(aleatoire(10)));
        u.setEmail(null);
        u.setPasswordHash(passwordEncoder.encode(HexFormat.of().formatHex(aleatoire(32))));
        u.setActif(false);
        u.setTelephoneVerifieLe(null);
        u.setEmailVerifieLe(null);
        utilisateurs.save(u);
        sessions.revoquerTous(citoyenId);
        audit.enregistrer("COMPTE_ANONYMISE", "Utilisateur", citoyenId, "SUCCESS");
    }

    private static byte[] aleatoire(int n) {
        byte[] octets = new byte[n];
        HASARD.nextBytes(octets);
        return octets;
    }
}
