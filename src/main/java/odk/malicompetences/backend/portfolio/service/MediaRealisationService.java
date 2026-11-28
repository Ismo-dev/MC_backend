package odk.malicompetences.backend.portfolio.service;

import odk.malicompetences.backend.permission.entity.CodePermission;

import odk.malicompetences.backend.portfolio.entity.MediaRealisation;
import odk.malicompetences.backend.portfolio.mapper.MediaRealisationMapper;
import odk.malicompetences.backend.portfolio.repository.MediaRealisationRepository;
import odk.malicompetences.backend.portfolio.dto.MediaRealisationRequest;
import odk.malicompetences.backend.portfolio.dto.MediaRealisationResponse;
import odk.malicompetences.backend.portfolio.entity.PortfolioRealisation;
import odk.malicompetences.backend.portfolio.repository.PortfolioRealisationRepository;

import odk.malicompetences.backend.common.security.Acces;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class MediaRealisationService {

    private final MediaRealisationRepository repository;
    private final PortfolioRealisationRepository realisationRepository;
    private final MediaRealisationMapper mapper;

    public MediaRealisationService(
            MediaRealisationRepository repository,
            PortfolioRealisationRepository realisationRepository,
            MediaRealisationMapper mapper
    ) {
        this.repository = repository;
        this.realisationRepository = realisationRepository;
        this.mapper = mapper;
    }

    public MediaRealisationResponse ajouter(
            UUID realisationId,
            MediaRealisationRequest request
    ) {
        PortfolioRealisation realisation =
                realisationRepository.findById(realisationId)
                        .orElseThrow(() -> new IllegalArgumentException("Réalisation introuvable"));
        Acces.exigerProprietaire(realisation.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);

        MediaRealisation media = new MediaRealisation();

        media.setPortfolioRealisation(realisation);
        Acces.exigerProprietaire(media.getPortfolioRealisation().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        media.setType(request.type());
        media.setUrl(request.urlMedia());
        media.setNomFichier(request.legende());

        return mapper.toResponse(repository.save(media), realisationId);
    }

    @Transactional(readOnly = true)
    public List<MediaRealisationResponse> trouverParRealisation(
            UUID realisationId
    ) {
        PortfolioRealisation realisation = realisationRepository.findById(realisationId)
                .orElseThrow(() -> new ResourceNotFoundException("Réalisation introuvable"));
        Acces.exigerProprietaire(realisation.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return repository
                .findByPortfolioRealisationId(realisationId)
                .stream()
                .map((MediaRealisation media) -> mapper.toResponse(media, media.getPortfolioRealisation().getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public MediaRealisationResponse getById(UUID id) {
        MediaRealisation media = repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Média introuvable"));
        Acces.exigerProprietaire(media.getPortfolioRealisation().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);

        return mapper.toResponse(media, media.getPortfolioRealisation().getId());
    }

    public MediaRealisationResponse modifier(
            UUID id,
            MediaRealisationRequest request) {

        MediaRealisation media = repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Média introuvable"));

        Acces.exigerProprietaire(media.getPortfolioRealisation().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        media.setType(request.type());
        media.setUrl(request.urlMedia());
        media.setNomFichier(request.legende());

        return mapper.toResponse(
                repository.save(media), media.getPortfolioRealisation().getId()
        );
    }

    public void supprimer(UUID id) {
        MediaRealisation media = repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Média introuvable"));

        Acces.exigerProprietaire(media.getPortfolioRealisation().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        repository.delete(media);
    }



    private PortfolioMediaStorageService stockage;

    @org.springframework.beans.factory.annotation.Autowired
    void setStockage(PortfolioMediaStorageService stockage) {
        this.stockage = stockage;
    }

    /**
     * Téléverse un fichier puis l'attache à la réalisation. Nom affiché : la légende, sinon le nom du fichier
     * (caractères de contrôle retirés, 255 au plus). Si l'enregistrement échoue, le fichier stocké est supprimé.
     */
    public odk.malicompetences.backend.portfolio.dto.MediaRealisationResponse televerser(
            java.util.UUID realisationId, org.springframework.web.multipart.MultipartFile fichier,
            odk.malicompetences.backend.portfolio.entity.TypeMedia type, String legende) {
        String url = stockage.store(fichier, type);
        String nom = legende == null || legende.isBlank() ? fichier.getOriginalFilename() : legende.trim();
        if (nom == null || nom.isBlank()) nom = "media";
        nom = nom.replaceAll("[\\p{Cntrl}]", "");
        if (nom.length() > 255) nom = nom.substring(0, 255);
        try {
            return ajouter(realisationId, new odk.malicompetences.backend.portfolio.dto.MediaRealisationRequest(type, url, nom));
        } catch (RuntimeException exception) {
            stockage.delete(url);
            throw exception;
        }
    }

    /** Supprime le média puis son fichier stocké. */
    public void supprimerAvecFichier(java.util.UUID id) {
        String url = getById(id).urlMedia();
        supprimer(id);
        stockage.delete(url);
    }
}
