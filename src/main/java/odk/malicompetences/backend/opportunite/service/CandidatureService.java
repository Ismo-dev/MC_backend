package odk.malicompetences.backend.opportunite.service;

import odk.malicompetences.backend.opportunite.entity.CandidatureOpportunite;
import odk.malicompetences.backend.opportunite.repository.CandidatureOpportuniteRepository;
import odk.malicompetences.backend.opportunite.dto.CandidatureRequest;
import odk.malicompetences.backend.opportunite.dto.CandidatureResponse;
import odk.malicompetences.backend.opportunite.entity.Opportunite;
import odk.malicompetences.backend.opportunite.mapper.OpportuniteMapper;
import odk.malicompetences.backend.opportunite.dto.OpportunitePourMoiResponse;
import odk.malicompetences.backend.opportunite.repository.OpportuniteRepository;
import odk.malicompetences.backend.opportunite.entity.StatutCandidature;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.notification.dto.NotificationRequest;
import odk.malicompetences.backend.notification.service.NotificationService;
import odk.malicompetences.backend.notification.entity.TypeNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Opportunités liées à une localité : alerte des citoyens de la localité à la publication,
 * candidatures ouvertes à tous, candidats locaux présentés en premier.
 */
@Service
@Transactional
public class CandidatureService {

    private static final Logger log = LoggerFactory.getLogger(CandidatureService.class);

    private final OpportuniteRepository opportuniteRepository;
    private final CandidatureOpportuniteRepository candidatureRepository;
    private final CitoyenRepository citoyenRepository;
    private final CitoyenCompetenceRepository citoyenCompetenceRepository;
    private final NotificationService notificationService;
    private final OpportuniteMapper mapper;

    public CandidatureService(OpportuniteRepository opportuniteRepository,
                              CandidatureOpportuniteRepository candidatureRepository,
                              CitoyenRepository citoyenRepository,
                              CitoyenCompetenceRepository citoyenCompetenceRepository,
                              NotificationService notificationService,
                              OpportuniteMapper mapper) {
        this.opportuniteRepository = opportuniteRepository;
        this.candidatureRepository = candidatureRepository;
        this.citoyenRepository = citoyenRepository;
        this.citoyenCompetenceRepository = citoyenCompetenceRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    // ----- Proximité -----

    static String proximite(Opportunite op, Citoyen c) {
        if (op.getRegion() == null && op.getCommune() == null) return "NATIONALE";
        var communeCitoyen = c == null ? null : c.getCommune();
        if (communeCitoyen == null) return "AUTRE";
        if (op.getCommune() != null) {
            if (op.getCommune().getId().equals(communeCitoyen.getId())) return "COMMUNE";
            var regionOp = op.getCommune().getRegion();
            return regionOp != null && communeCitoyen.getRegion() != null
                    && regionOp.getId().equals(communeCitoyen.getRegion().getId()) ? "REGION" : "AUTRE";
        }
        return communeCitoyen.getRegion() != null && op.getRegion().getId().equals(communeCitoyen.getRegion().getId())
                ? "REGION" : "AUTRE";
    }

    private static int rang(String proximite) {
        return switch (proximite) {
            case "COMMUNE" -> 0;
            case "REGION" -> 1;
            case "NATIONALE" -> 2;
            default -> 3;
        };
    }

    /** Opportunités visibles pour un citoyen : celles de sa commune puis de sa région d'abord. */
    @Transactional(readOnly = true)
    public List<OpportunitePourMoiResponse> pourMoi(UUID citoyenId) {
        Citoyen c = citoyenRepository.findById(citoyenId).orElse(null);
        java.util.Set<UUID> secteurs = secteursDe(citoyenId);
        return opportuniteRepository.findVisibles(StatutOpportunite.PUBLIEE, LocalDate.now()).stream()
                .filter(op -> concerneSecteurs(op, secteurs))
                .map(op -> {
                    var candidature = candidatureRepository.findByOpportuniteIdAndCitoyenId(op.getId(), citoyenId);
                    return new OpportunitePourMoiResponse(mapper.toResponse(op), proximite(op, c),
                            candidature.isPresent(), candidature.map(CandidatureOpportunite::getStatut).orElse(null));
                })
                .sorted(Comparator.comparingInt((OpportunitePourMoiResponse o) -> rang(o.proximite()))
                        .thenComparing(o -> o.opportunite().datePublication(), Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    // ----- Candidatures -----

    public CandidatureResponse postuler(UUID opportuniteId, UUID citoyenId, CandidatureRequest request) {
        Opportunite op = opportuniteRepository.findVisibleById(opportuniteId, StatutOpportunite.PUBLIEE, LocalDate.now())
                .orElseThrow(() -> new ResourceNotFoundException("Opportunité introuvable ou close."));
        Citoyen c = citoyenRepository.findById(citoyenId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil citoyen introuvable."));
        if (candidatureRepository.existsByOpportuniteIdAndCitoyenId(opportuniteId, citoyenId)) {
            throw new IllegalStateException("Vous avez déjà postulé à cette opportunité.");
        }
        CandidatureOpportunite cand = new CandidatureOpportunite();
        cand.setOpportunite(op);
        cand.setCitoyen(c);
        cand.setMessage(request == null || request.message() == null || request.message().isBlank() ? null : request.message().trim());
        cand.setStatut(StatutCandidature.ENVOYEE);
        String p = proximite(op, c);
        cand.setLocale("COMMUNE".equals(p) || "REGION".equals(p));
        cand.setDateCandidature(LocalDateTime.now());
        return versReponse(candidatureRepository.save(cand));
    }

    @Transactional(readOnly = true)
    public List<CandidatureResponse> mesCandidatures(UUID citoyenId) {
        return candidatureRepository.findByCitoyenIdOrderByDateCandidatureDesc(citoyenId).stream().map(this::versReponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CandidatureResponse> candidaturesDe(UUID opportuniteId) {
        Opportunite op = opportuniteRepository.findById(opportuniteId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunité introuvable."));
        if (!OpportuniteService.peutGerer(op)) {
            throw new ResourceNotFoundException("Opportunité introuvable.");
        }
        return candidatureRepository.findByOpportuniteIdOrderByLocaleDescDateCandidatureAsc(opportuniteId).stream()
                .map(this::versReponse).toList();
    }

    public CandidatureResponse changerStatut(UUID candidatureId, StatutCandidature statut) {
        CandidatureOpportunite cand = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable."));
        if (!OpportuniteService.peutGerer(cand.getOpportunite())) {
            throw new ResourceNotFoundException("Candidature introuvable.");
        }
        cand.setStatut(statut);
        CandidatureOpportunite saved = candidatureRepository.save(cand);
        if (statut == StatutCandidature.RETENUE) {
            notifier(List.of(cand.getCitoyen().getId()), "Candidature retenue",
                    "Votre candidature à « " + cand.getOpportunite().getTitre() + " » a été retenue. Vous serez contacté prochainement.");
        }
        return versReponse(saved);
    }

    private CandidatureResponse versReponse(CandidatureOpportunite c) {
        Citoyen cit = c.getCitoyen();
        var commune = cit.getCommune();
        var competences = citoyenCompetenceRepository.findByCitoyenId(cit.getId());
        return new CandidatureResponse(
                c.getId(), c.getOpportunite().getId(), c.getOpportunite().getTitre(), cit.getId(),
                (cit.getPrenom() == null ? "" : cit.getPrenom() + " ") + (cit.getNom() == null ? "" : cit.getNom()),
                cit.getUtilisateur() != null ? cit.getUtilisateur().getTelephone() : null,
                commune != null ? commune.getNom() : null,
                commune != null && commune.getRegion() != null ? commune.getRegion().getNom() : null,
                c.isLocale(), competences.size(),
                (int) competences.stream().filter(cc -> cc.getEtat() == EtatCompetence.VALIDEE).count(),
                c.getMessage(), c.getStatut(), c.getDateCandidature());
    }

    // ----- Alerte des citoyens de la localité -----

    /** À la première publication, prévient les citoyens de la commune (ou de la région) concernée. */
    /**
     * Alerte les citoyens ciblés par une annonce publiée (une seule fois) : ceux de sa localité, restreints à son
     * secteur s'il est précisé ; sans localité, ceux du secteur dans tout le Mali. Une annonce nationale tous
     * secteurs n'envoie pas d'alerte (elle reste dans le fil). Seuls les comptes actifs sont alertés.
     */
    public int diffuser(UUID opportuniteId) {
        Opportunite op = opportuniteRepository.findById(opportuniteId).orElse(null);
        if (op == null || op.getStatut() != StatutOpportunite.PUBLIEE || op.getDateDiffusion() != null) return 0;
        boolean localite = op.getRegion() != null || op.getCommune() != null;
        if (!localite && op.getSecteur() == null) return 0;
        java.util.Set<UUID> duSecteur = op.getSecteur() == null ? null
                : new java.util.HashSet<>(citoyenCompetenceRepository.citoyensDuSecteur(op.getSecteur().getId()));
        List<Citoyen> cibles = !localite
                ? citoyenRepository.findAllById(duSecteur)
                : op.getCommune() != null
                ? citoyenRepository.findByCommune_Id(op.getCommune().getId())
                : citoyenRepository.findByCommune_Region_Id(op.getRegion().getId());
        List<UUID> destinataires = cibles.stream()
                .filter(cit -> duSecteur == null || duSecteur.contains(cit.getId()))
                .filter(cit -> cit.getUtilisateur() != null && cit.getUtilisateur().isActif())
                .map(Citoyen::getId)
                .toList();
        op.setDateDiffusion(LocalDateTime.now());
        opportuniteRepository.save(op);
        if (destinataires.isEmpty()) return 0;
        String lieu = op.getCommune() != null ? op.getCommune().getNom()
                : op.getRegion() != null ? "votre région" : "tout le Mali";
        String secteur = op.getSecteur() != null ? " (secteur " + op.getSecteur().getNom() + ")" : "";
        notifier(destinataires,
                localite ? "Nouvelle opportunité près de chez vous" : "Nouvelle opportunité dans votre secteur",
                "« " + op.getTitre() + " » concerne " + lieu + secteur + ". Postulez dès maintenant.");
        return destinataires.size();
    }

    /** Secteurs des compétences déclarées par le citoyen. */
    private java.util.Set<UUID> secteursDe(UUID citoyenId) {
        java.util.Set<UUID> secteurs = new java.util.HashSet<>();
        for (var cc : citoyenCompetenceRepository.findByCitoyenId(citoyenId)) {
            var competence = cc.getCompetence();
            if (competence != null && competence.getMetier() != null && competence.getMetier().getBrancheActivite() != null) {
                secteurs.add(competence.getMetier().getBrancheActivite().getId());
            }
        }
        return secteurs;
    }

    /**
     * Une annonce ciblée sur un secteur n'est proposée qu'aux citoyens de ce secteur. Un citoyen qui n'a encore
     * déclaré aucune compétence voit toutes les annonces (on ne peut pas encore juger).
     */
    static boolean concerneSecteurs(Opportunite op, java.util.Set<UUID> secteursCitoyen) {
        return op.getSecteur() == null || secteursCitoyen.isEmpty() || secteursCitoyen.contains(op.getSecteur().getId());
    }

    private void notifier(List<UUID> destinataires, String titre, String message) {
        try {
            notificationService.creerEtEnvoyerNotification(new NotificationRequest(titre, message, TypeNotification.OPPORTUNITE, destinataires));
        } catch (RuntimeException e) {
            // L'alerte ne doit jamais empêcher la publication ou la décision.
            log.warn("Notification non envoyée : {}", e.getMessage());
        }
    }
}
