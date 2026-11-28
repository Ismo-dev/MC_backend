package odk.malicompetences.backend.opportunite.service;

import odk.malicompetences.backend.opportunite.repository.CandidatureOpportuniteRepository;
import odk.malicompetences.backend.opportunite.entity.CategorieOpportunite;
import odk.malicompetences.backend.opportunite.repository.CategorieOpportuniteRepository;
import odk.malicompetences.backend.opportunite.entity.Opportunite;
import odk.malicompetences.backend.opportunite.mapper.OpportuniteMapper;
import odk.malicompetences.backend.opportunite.repository.OpportuniteRepository;
import odk.malicompetences.backend.opportunite.dto.OpportuniteRequest;
import odk.malicompetences.backend.opportunite.dto.OpportuniteResponse;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OpportuniteService {

    private final OpportuniteRepository opportuniteRepository;
    private final CategorieOpportuniteRepository categorieRepository;
    private final OpportuniteMapper mapper;

    public OpportuniteService(
            OpportuniteRepository opportuniteRepository,
            CategorieOpportuniteRepository categorieRepository,
            OpportuniteMapper mapper
    ) {
        this.opportuniteRepository = opportuniteRepository;
        this.categorieRepository = categorieRepository;
        this.mapper = mapper;
    }

    private odk.malicompetences.backend.territoire.repository.TerritoireRepository regionRepository;
    private odk.malicompetences.backend.territoire.repository.CommuneRepository communeRepository;
    private CandidatureOpportuniteRepository candidatureRepository;
    private odk.malicompetences.backend.competence.repository.BrancheActiviteRepository secteurRepository;

    /** Référentiels territoriaux et sectoriels, candidatures (injectés par Spring ; absents dans les tests unitaires). */
    @org.springframework.beans.factory.annotation.Autowired
    void setDependances(odk.malicompetences.backend.territoire.repository.TerritoireRepository regionRepository,
                        odk.malicompetences.backend.territoire.repository.CommuneRepository communeRepository,
                        CandidatureOpportuniteRepository candidatureRepository,
                        odk.malicompetences.backend.competence.repository.BrancheActiviteRepository secteurRepository) {
        this.regionRepository = regionRepository;
        this.communeRepository = communeRepository;
        this.candidatureRepository = candidatureRepository;
        this.secteurRepository = secteurRepository;
    }

    /** Secteur visé : facultatif ; un identifiant inconnu est refusé. */
    private void appliquerSecteur(Opportunite op, OpportuniteRequest request) {
        op.setSecteur(request.secteurId() == null || secteurRepository == null ? null
                : secteurRepository.findById(request.secteurId())
                .orElseThrow(() -> new ResourceNotFoundException("Secteur d'activité introuvable.")));
    }

    /** Localité de l'opportunité : la commune impose sa région ; aucune des deux = tout le Mali. */
    private void appliquerLocalite(Opportunite op, OpportuniteRequest request) {
        if (regionRepository == null || communeRepository == null) return;
        odk.malicompetences.backend.territoire.entity.Commune commune = request.communeId() == null ? null
                : communeRepository.findById(request.communeId())
                .orElseThrow(() -> new ResourceNotFoundException("Commune introuvable."));
        odk.malicompetences.backend.territoire.entity.Territoire region = commune != null ? commune.getRegion()
                : request.regionId() == null ? null
                : regionRepository.findById(request.regionId())
                .orElseThrow(() -> new ResourceNotFoundException("Région introuvable."));
        if (commune != null && request.regionId() != null && region != null && !region.getId().equals(request.regionId())) {
            throw new IllegalArgumentException("La commune choisie n'appartient pas à la région indiquée.");
        }
        op.setRegion(region);
        op.setCommune(commune);
    }

    public OpportuniteResponse creerOpportunite(OpportuniteRequest request) {
        CategorieOpportunite categorie = categorieRepository.findById(request.categorieId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Catégorie non trouvée avec l'id : " + request.categorieId()));

        Opportunite opportunite = mapper.toEntity(request, categorie);
        opportunite.setPublieeParId(Acces.utilisateurId().orElse(null));
        appliquerLocalite(opportunite, request);
        appliquerSecteur(opportunite, request);
        return mapper.toResponse(opportuniteRepository.save(opportunite));
    }

    /** Retourne uniquement les opportunités publiées et non expirées. */
    @Transactional(readOnly = true)
    public List<OpportuniteResponse> listerToutes() {
        return opportuniteRepository.findVisibles(StatutOpportunite.PUBLIEE, LocalDate.now())
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    /** Liste publique filtrée par région, secteur et type (chaque filtre est facultatif). */
    @Transactional(readOnly = true)
    public List<OpportuniteResponse> listerVisibles(UUID regionId, UUID secteurId,
                                                    odk.malicompetences.backend.opportunite.entity.TypeOpportunite type) {
        if (regionId == null && secteurId == null && type == null) {
            return listerToutes();
        }
        return opportuniteRepository.findVisiblesFiltrees(StatutOpportunite.PUBLIEE, LocalDate.now(), regionId, secteurId, type)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    /** Réservé à l'espace de gestion : inclut brouillons et archives. */
    @Transactional(readOnly = true)
    public List<OpportuniteResponse> listerPourGestion() {
        List<Opportunite> annonces = Acces.estAdministrateur()
                ? opportuniteRepository.findAll()
                : Acces.utilisateurId().map(opportuniteRepository::findByPublieeParId).orElse(List.of());
        return annonces.stream()
                .map(mapper::toResponse)
                .toList();
    }

    /** Un détail public n'est accessible que si l'opportunité est visible. */
    @Transactional(readOnly = true)
    public OpportuniteResponse trouverParId(UUID id) {
        Opportunite op = opportuniteRepository.findVisibleById(
                        id, StatutOpportunite.PUBLIEE, LocalDate.now())
                .orElseThrow(() -> new ResourceNotFoundException("Opportunité non trouvée."));
        return mapper.toResponse(op);
    }

    @Transactional(readOnly = true)
    public OpportuniteResponse trouverPourGestion(UUID id) {
        return mapper.toResponse(exigerGestion(id));
    }

    public OpportuniteResponse modifierOpportunite(UUID id, OpportuniteRequest request) {
        Opportunite op = exigerGestion(id);

        CategorieOpportunite categorie = null;
        if (request.categorieId() != null) {
            categorie = categorieRepository.findById(request.categorieId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Catégorie non trouvée avec l'id : " + request.categorieId()));
        }

        mapper.updateEntity(request, op, categorie);
        appliquerLocalite(op, request);
        appliquerSecteur(op, request);
        return mapper.toResponse(opportuniteRepository.save(op));
    }

    public void supprimerOpportunite(UUID id) {
        exigerGestion(id);
        if (candidatureRepository != null) {
            candidatureRepository.deleteAll(candidatureRepository.findByOpportuniteIdOrderByLocaleDescDateCandidatureAsc(id));
        }
        opportuniteRepository.deleteById(id);
    }

    /**
     * L'annonce doit être gérée par le compte connecté : l'administration nationale gère tout, un partenaire
     * habilité (opportunity:publish) seulement les annonces qu'il a publiées. Une annonce d'un autre : 404.
     */
    public Opportunite exigerGestion(UUID id) {
        Opportunite op = opportuniteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunité non trouvée avec l'id : " + id));
        if (!peutGerer(op)) {
            throw new ResourceNotFoundException("Opportunité non trouvée avec l'id : " + id);
        }
        return op;
    }

    public static boolean peutGerer(Opportunite op) {
        return Acces.estAdministrateur()
                || (op.getPublieeParId() != null && Acces.utilisateurId().map(op.getPublieeParId()::equals).orElse(false));
    }
}
