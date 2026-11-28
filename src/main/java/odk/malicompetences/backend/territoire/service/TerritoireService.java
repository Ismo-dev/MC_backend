package odk.malicompetences.backend.territoire.service;

import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;
import odk.malicompetences.backend.territoire.mapper.TerritoireMapper;
import odk.malicompetences.backend.territoire.repository.TerritoireRepository;
import odk.malicompetences.backend.territoire.dto.TerritoireRequest;
import odk.malicompetences.backend.territoire.dto.TerritoireResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class TerritoireService {

    private final TerritoireRepository regionRepository;
    private final TerritoireMapper regionMapper;

    private HierarchieTerritoriale hierarchie;

    @org.springframework.beans.factory.annotation.Autowired
    void setHierarchie(HierarchieTerritoriale hierarchie) {
        this.hierarchie = hierarchie;
    }

    public TerritoireService(TerritoireRepository regionRepository, TerritoireMapper regionMapper) {
        this.regionRepository = regionRepository;
        this.regionMapper = regionMapper;
    }

    public TerritoireResponse creerRegion(TerritoireRequest request) {
        Territoire region = regionMapper.toEntity(request);
        Territoire parent = parent(request.parentId());
        hierarchie.verifierTerritoire(region.getNiveau(), parent);
        region.setParent(parent);
        long count = regionRepository.countByNiveau(region.getNiveau());
        long maximum = region.getNiveau() == NiveauTerritoire.DISTRICT ? 1
                : region.getNiveau() == NiveauTerritoire.CERCLE ? Long.MAX_VALUE : 19;
        if (count >= maximum) {
            throw new IllegalStateException(region.getNiveau() == NiveauTerritoire.DISTRICT
                    ? "Le référentiel ne peut contenir qu'un seul district."
                    : "Le référentiel national contient déjà ses 19 régions.");
        }
        return regionMapper.toResponse(regionRepository.save(region));
    }

    @Transactional(readOnly = true)
    public TerritoireResponse trouverParId(UUID id) {
        Territoire region = regionRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Région non trouvée avec l'id : " + id));
        return regionMapper.toResponse(region);
    }

    @Transactional(readOnly = true)
    public List<TerritoireResponse> listerToutes() {
        // Régions et district uniquement : les cercles se listent par région (listerCercles).
        return regionRepository.findAllByNiveauNot(NiveauTerritoire.CERCLE).stream()
                .map(regionMapper::toResponse)
                .collect(Collectors.toList());
    }

    public TerritoireResponse modifierRegion(UUID id, TerritoireRequest request) {
        Territoire region = regionRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Région non trouvée avec l'id : " + id));

        if (region.getCodeStable() != null && request.codeStable() != null
                && !region.getCodeStable().equals(request.codeStable())) {
            throw new IllegalStateException("Le code territorial stable est immuable une fois attribué.");
        }
        if (request.codeStable() != null && regionRepository.findByCodeStable(request.codeStable())
                .filter(existing -> !existing.getId().equals(id)).isPresent()) {
            throw new IllegalStateException("Ce code territorial est déjà utilisé.");
        }
        if (request.niveau() != null && region.getNiveau() != null && !region.getNiveau().equals(request.niveau())) {
            throw new IllegalStateException("Le niveau territorial est immuable une fois attribué.");
        }
        Territoire parent = request.parentId() != null ? parent(request.parentId()) : region.getParent();
        hierarchie.verifierTerritoire(region.getNiveau(), parent);
        region.setParent(parent);
        regionMapper.updateEntity(request, region);
        return regionMapper.toResponse(regionRepository.save(region));
    }

    @Transactional(readOnly = true)
    public List<TerritoireResponse> listerCercles(UUID regionId) {
        return regionRepository.findAllByParent_IdAndNiveau(regionId, NiveauTerritoire.CERCLE).stream()
                .sorted(java.util.Comparator.comparing(Territoire::getNom))
                .map(regionMapper::toResponse)
                .collect(Collectors.toList());
    }

    private Territoire parent(UUID parentId) {
        if (parentId == null) return null;
        return regionRepository.findById(parentId)
                .orElseThrow(() -> new IllegalArgumentException("Territoire parent introuvable."));
    }

    public void supprimerRegion(UUID id) {
        if (!regionRepository.existsById(id)) {
            throw new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Région non trouvée avec l'id : " + id);
        }
        regionRepository.deleteById(id);
    }

    static final int REGIONS_ATTENDUES = 19, DISTRICTS_ATTENDUS = 1;

    /**
     * Référentiel des cartes (espace Institution) : régions, district, cercles ou tous (hors cercles). Refuse de
     * répondre (503) si le référentiel est incomplet : 19 régions et 1 district, aux codes stables uniques.
     */
    @Transactional(readOnly = true)
    public java.util.List<TerritoireResponse> referentielCartographique(String niveau) {
        String filtre = niveau == null ? "REGION" : niveau.trim().toUpperCase(java.util.Locale.ROOT);
        java.util.List<odk.malicompetences.backend.territoire.entity.Territoire> territoires;
        int attendu;
        if ("TOUS".equals(filtre)) {
            territoires = regionRepository.findAllByNiveauNot(odk.malicompetences.backend.territoire.entity.NiveauTerritoire.CERCLE);
            attendu = REGIONS_ATTENDUES + DISTRICTS_ATTENDUS;
        } else {
            odk.malicompetences.backend.territoire.entity.NiveauTerritoire type;
            try {
                type = odk.malicompetences.backend.territoire.entity.NiveauTerritoire.valueOf(filtre);
            } catch (IllegalArgumentException ex) {
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "Niveau territorial invalide. Valeurs admises : REGION, DISTRICT, CERCLE, TOUS.");
            }
            territoires = regionRepository.findAllByNiveau(type);
            attendu = switch (type) {
                case REGION -> REGIONS_ATTENDUES;
                case DISTRICT -> DISTRICTS_ATTENDUS;
                default -> territoires.size();
            };
        }
        boolean codesInvalides = territoires.stream().anyMatch(r -> r.getCodeStable() == null || r.getCodeStable().isBlank())
                || territoires.stream().map(odk.malicompetences.backend.territoire.entity.Territoire::getCodeStable).distinct().count() != territoires.size();
        boolean niveauxInvalides = "TOUS".equals(filtre)
                && (territoires.stream().filter(r -> r.getNiveau() == odk.malicompetences.backend.territoire.entity.NiveauTerritoire.REGION).count() != REGIONS_ATTENDUES
                || territoires.stream().filter(r -> r.getNiveau() == odk.malicompetences.backend.territoire.entity.NiveauTerritoire.DISTRICT).count() != DISTRICTS_ATTENDUS);
        if (territoires.size() != attendu || codesInvalides || niveauxInvalides) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "Référentiel territorial incomplet : 19 régions et 1 district, avec des codes stables uniques, sont requis.");
        }
        return territoires.stream().map(regionMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TerritoireResponse parCodeStable(String codeStable) {
        return regionRepository.findByCodeStable(codeStable)
                .map(regionMapper::toResponse)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Territoire introuvable."));
    }
}
