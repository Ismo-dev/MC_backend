package odk.malicompetences.backend.talent.service;

import odk.malicompetences.backend.talent.dto.TalentCompetenceResponse;
import odk.malicompetences.backend.talent.dto.TalentFiltres;
import odk.malicompetences.backend.talent.dto.TalentMatchingResponse;
import odk.malicompetences.backend.talent.dto.TalentRechercheResponse;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.besoin.repository.BesoinCompetenceRepository;
import odk.malicompetences.backend.besoin.repository.BesoinRepository;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.citoyen.service.ProfilCompletudeService;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import odk.malicompetences.backend.portfolio.repository.PortfolioRealisationRepository;
import odk.malicompetences.backend.territoire.entity.Commune;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TalentRechercheService {

    private final CitoyenRepository citoyenRepository;
    private final CitoyenCompetenceRepository citoyenCompetenceRepository;
    private final BesoinRepository besoinRepository;
    private final BesoinCompetenceRepository besoinCompetenceRepository;
    private final PortfolioRealisationRepository portfolioRealisationRepository;
    private final ProfilCompletudeService profilCompletudeService;

    private MatchingService matching;

    @org.springframework.beans.factory.annotation.Autowired
    void setMatching(MatchingService matching) {
        this.matching = matching;
    }

    public TalentRechercheService(
            CitoyenRepository citoyenRepository,
            CitoyenCompetenceRepository citoyenCompetenceRepository,
            BesoinRepository besoinRepository,
            BesoinCompetenceRepository besoinCompetenceRepository,
            PortfolioRealisationRepository portfolioRealisationRepository,
            ProfilCompletudeService profilCompletudeService
    ) {
        this.citoyenRepository = citoyenRepository;
        this.citoyenCompetenceRepository = citoyenCompetenceRepository;
        this.besoinRepository = besoinRepository;
        this.besoinCompetenceRepository = besoinCompetenceRepository;
        this.portfolioRealisationRepository = portfolioRealisationRepository;
        this.profilCompletudeService = profilCompletudeService;
    }

    public List<TalentRechercheResponse> rechercher(
            String competence,
            String metier,
            String localisation,
            String disponibilite
    ) {
        return rechercher(new TalentFiltres(competence, metier, localisation, disponibilite,
                null, null, null, null, null, null), null, null);
    }

    /**
     * Recherche multicritère exécutée en base (cahier des charges v2.0, §4.4), résultats anonymisés.
     * Si {@code size} est fourni, renvoie la page demandée (page commence à 0) ; sinon toute la liste.
     */
    public List<TalentRechercheResponse> rechercher(TalentFiltres f, Integer page, Integer size) {
        java.util.Set<EtatCompetence> etats = f.etat() != null ? java.util.Set.of(f.etat())
                : Boolean.TRUE.equals(f.verifie()) ? java.util.Set.of(EtatCompetence.VALIDEE, EtatCompetence.TESTEE) : null;
        UUID noeud = f.domeId() != null ? f.domeId() : f.competenceId() != null ? f.competenceId() : f.metierId();
        org.springframework.data.jpa.domain.Specification<Citoyen> critere = CriteresTalent.tous(
                CriteresTalent.visibles(),
                CriteresTalent.competence(noeud, f.niveauMin(), etats),
                // Un deuxième identifiant (métier ET compétence) restreint encore.
                f.metierId() != null && noeud != f.metierId() ? CriteresTalent.competence(f.metierId(), f.niveauMin(), etats) : null,
                CriteresTalent.territoire(f.regionId()),
                CriteresTalent.commune(f.communeId()),
                CriteresTalent.quartier(f.quartierId()),
                CriteresTalent.disponibilite(f.disponibilite()),
                CriteresTalent.diaspora(f.diaspora()),
                CriteresTalent.texte(f.competence(), true, false),
                CriteresTalent.texte(f.metier(), true, false),
                CriteresTalent.texte(f.localisation(), false, true),
                CriteresTalent.texte(f.q(), true, true));
        org.springframework.data.domain.Sort ordre = org.springframework.data.domain.Sort.by("id");
        List<Citoyen> trouves = size != null && size > 0
                ? citoyenRepository.findAll(critere, org.springframework.data.domain.PageRequest.of(
                        Math.max(page == null ? 0 : page, 0), Math.min(size, 100), ordre)).getContent()
                : citoyenRepository.findAll(critere, ordre);
        return trouves.stream().map(this::toResponse).toList();
    }

    public TalentRechercheResponse trouverParId(UUID id) {
        Citoyen citoyen = citoyenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profil talent introuvable."));
        profilCompletudeService.exigerVisible(citoyen);
        return toResponse(citoyen);
    }

    public List<TalentMatchingResponse> correspondances(UUID besoinId, UUID organisationId, boolean administrateur) {
        Besoin besoin = besoinRepository.findById(besoinId)
                .orElseThrow(() -> new ResourceNotFoundException("Besoin introuvable."));
        if (!administrateur && !besoin.getOrganisation().getId().equals(organisationId)) {
            throw new AccessDeniedException("Accès refusé à ce besoin.");
        }
        return matching.classer(besoin).stream().map(c -> versReponse(c.citoyen(), c.detail())).toList();
    }





    private TalentMatchingResponse versReponse(Citoyen citoyen, ScoreCorrespondance.Detail d) {
        String grade = d.total() >= 80 ? "EXCELLENT" : d.total() >= 50 ? "BON" : "MOYEN";
        return new TalentMatchingResponse(citoyen.getId(), toResponse(citoyen), d.total(), d.correspondantes().size(),
                grade, d.correspondantes(), d.manquantes(),
                "Compétences " + d.competences() + "/100 (40 %), vérification " + d.verification()
                        + "/100 (30 %), proximité " + d.proximite() + "/100 (20 %), expérience " + d.experience() + "/100 (10 %).",
                d.competences(), d.verification(), d.proximite(), d.experience());
    }

    private int level(NiveauCompetence niveau) {
        return switch (niveau) {
            case DEBUTANT -> 1;
            case INTERMEDIAIRE -> 2;
            case EXPERT -> 3;
        };
    }

    private TalentRechercheResponse toResponse(Citoyen citoyen) {
        List<CitoyenCompetence> links =
                citoyenCompetenceRepository.findByCitoyenId(citoyen.getId());
        List<TalentCompetenceResponse> skills = links.stream()
                .map(link -> new TalentCompetenceResponse(
                        link.getCompetence().getId(),
                        link.getCompetence().getNom(),
                        link.getCompetence().getId(),
                        link.getNiveau(),
                        link.getEtat() == EtatCompetence.VALIDEE,
                        !link.getPreuves().isEmpty(),
                        link.getParcours()))
                .distinct()
                .toList();
        String metier = links.stream()
                .map(link -> link.getCompetence().getMetier().getNom())
                .findFirst().orElse(null);
        String secteur = links.stream()
                .map(link -> link.getCompetence().getBrancheActivite())
                .filter(java.util.Objects::nonNull)
                .map(b -> b.getNom())
                .findFirst().orElse(null);
        List<UUID> metierIds = links.stream()
                .map(link -> link.getCompetence().getMetier().getId())
                .distinct()
                .toList();
        int nbValidations = (int) links.stream()
                .filter(link -> link.getEtat() == EtatCompetence.VALIDEE).count();
        int nbPreuves = links.stream().mapToInt(link -> link.getPreuves().size()).sum();
        boolean aPortfolio = !portfolioRealisationRepository.findByCitoyenId(citoyen.getId()).isEmpty();
        Commune commune = citoyen.getCommune();
        return new TalentRechercheResponse(
                citoyen.getId(),
                odk.malicompetences.backend.miseenrelation.service.VisibiliteContact.pseudo(citoyen.getId()),
                metier,
                secteur,
                commune == null ? null : commune.getNom(),
                citoyen.getDisponibilite(),
                citoyen.getDisponibilite() == odk.malicompetences.backend.citoyen.entity.Disponibilite.DISPONIBLE,
                skills,
                commune == null ? null : commune.getRegion().getId(),
                commune == null ? null : commune.getRegion().getNom(),
                commune == null ? null : commune.getId(),
                commune == null ? null : commune.getNom(),
                metierIds,
                nbValidations,
                nbPreuves,
                aPortfolio
        );
    }
}
