package odk.malicompetences.backend.territoire.service;

import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.mapper.CommuneMapper;
import odk.malicompetences.backend.territoire.repository.CommuneRepository;
import odk.malicompetences.backend.territoire.dto.CommuneRequest;
import odk.malicompetences.backend.territoire.dto.CommuneResponse;
import odk.malicompetences.backend.territoire.entity.Territoire;
import odk.malicompetences.backend.territoire.repository.TerritoireRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class CommuneService {

    private final CommuneRepository communeRepository;
    private final TerritoireRepository regionRepository;
    private final CommuneMapper communeMapper;

    public CommuneService(
            CommuneRepository communeRepository,
            TerritoireRepository regionRepository,
            CommuneMapper communeMapper
    ) {
        this.communeRepository = communeRepository;
        this.regionRepository = regionRepository;
        this.communeMapper = communeMapper;
    }

    public CommuneResponse creerCommune(CommuneRequest request) {
        Territoire region = regionRepository.findById(request.regionId())
                .orElseThrow(() -> new IllegalArgumentException("Région introuvable."));
        Territoire[] rattachement = hierarchie.rattachementCommune(region, cercle(request.cercleId()));

        Commune commune = communeMapper.toEntity(request, rattachement[0]);
        commune.setCercle(rattachement[1]);
        return communeMapper.toResponse(communeRepository.save(commune));
    }

    @Transactional(readOnly = true)
    public CommuneResponse trouverParId(UUID id) {
        Commune commune = communeRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Commune non trouvée avec l'id : " + id));
        return communeMapper.toResponse(commune);
    }

    @Transactional(readOnly = true)
    public List<CommuneResponse> listerToutes() {
        return communeRepository.findAll().stream()
                .map(communeMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CommuneResponse> listerParRegion(UUID regionId) {
        return communeRepository.findByRegionId(regionId).stream()
                .map(communeMapper::toResponse)
                .collect(Collectors.toList());
    }

    public CommuneResponse modifierCommune(UUID id, CommuneRequest request) {
        Commune commune = communeRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Commune non trouvée avec l'id : " + id));

        Territoire region = null;
        if (request.regionId() != null) {
            region = regionRepository.findById(request.regionId())
                    .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Région non trouvée avec l'id : " + request.regionId()));
        }

        Territoire[] rattachement = hierarchie.rattachementCommune(
                region != null ? region : commune.getRegion(),
                request.cercleId() != null ? cercle(request.cercleId()) : (region == null ? commune.getCercle() : null));
        communeMapper.updateEntity(request, commune, rattachement[0]);
        commune.setCercle(rattachement[1]);
        return communeMapper.toResponse(communeRepository.save(commune));
    }

    private Territoire cercle(UUID cercleId) {
        if (cercleId == null) return null;
        return regionRepository.findById(cercleId)
                .orElseThrow(() -> new IllegalArgumentException("Cercle introuvable."));
    }

    private HierarchieTerritoriale hierarchie;

    @org.springframework.beans.factory.annotation.Autowired
    void setHierarchie(HierarchieTerritoriale hierarchie) {
        this.hierarchie = hierarchie;
    }

    public void supprimerCommune(UUID id) {
        if (!communeRepository.existsById(id)) {
            throw new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Commune non trouvée avec l'id : " + id);
        }
        communeRepository.deleteById(id);
    }
}