package odk.malicompetences.backend.portfolio.service;

import odk.malicompetences.backend.portfolio.repository.MediaRealisationRepository;

import odk.malicompetences.backend.common.security.Acces;

import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.preuve.repository.PreuveRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PortfolioMediaAccessService {

    private final PreuveRepository preuveRepository;
    private final MediaRealisationRepository mediaRepository;
    private final CitoyenRepository citoyenRepository;

    private final odk.malicompetences.backend.validation.repository.ValidationRepository validationRepository;

    public PortfolioMediaAccessService(
            PreuveRepository preuveRepository,
            MediaRealisationRepository mediaRepository,
            CitoyenRepository citoyenRepository,
            odk.malicompetences.backend.validation.repository.ValidationRepository validationRepository
    ) {
        this.preuveRepository = preuveRepository;
        this.mediaRepository = mediaRepository;
        this.citoyenRepository = citoyenRepository;
        this.validationRepository = validationRepository;
    }

    public void verifierAcces(String fileName, Authentication authentication) {
        if (Acces.estAdministrateur(authentication)) {
            return;
        }
        UUID citoyenId;
        try {
            citoyenId = UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException exception) {
            throw new AccessDeniedException("Accès à ce média refusé");
        }
        String url = PortfolioMediaStorageService.MEDIA_URL_PREFIX + fileName;
        boolean proprietairePreuve = preuveRepository.existsByUrlAndCitoyenId(url, citoyenId);
        boolean proprietairePortfolio = mediaRepository.existsByUrlAndCitoyenId(url, citoyenId);
        // La photo de profil est stockée au même endroit : son propriétaire doit pouvoir l'afficher.
        boolean photoDeProfil = citoyenRepository.existsByIdAndPhotoUrl(citoyenId, url);
        // L'évaluateur chargé d'une demande de validation peut ouvrir la preuve qu'il examine.
        boolean preuveAEvaluer = validationRepository.existsByPreuve_FichierUrlAndValideePar_Id(url, citoyenId);
        if (!proprietairePreuve && !proprietairePortfolio && !photoDeProfil && !preuveAEvaluer) {
            throw new AccessDeniedException("Accès à ce média refusé");
        }
    }
}
