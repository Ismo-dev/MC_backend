package odk.malicompetences.backend.portfolio.service;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.LienSigneService;
import odk.malicompetences.backend.common.dto.LienSigne;
import odk.malicompetences.backend.portfolio.dto.FichierMediaSigne;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Médias du portfolio et des preuves servis par URL signée temporaire (cahier des charges v2.0, §5). */
@Service
public class MediaSigneService {

    public static final String LIEN_BASE = "/api/v1/medias-signes/";

    private final PortfolioMediaAccessService acces;
    private final PortfolioMediaStorageService stockage;
    private final LienSigneService liens;

    public MediaSigneService(PortfolioMediaAccessService acces, PortfolioMediaStorageService stockage, LienSigneService liens) {
        this.acces = acces;
        this.stockage = stockage;
        this.liens = liens;
    }

    /** Lien signé, après contrôle d'accès du compte connecté. */
    public LienSigne lienSigne(String fileName) {
        acces.verifierAcces(fileName, SecurityContextHolder.getContext().getAuthentication());
        return liens.signer(LIEN_BASE, fileName);
    }

    /** Fichier demandé par lien signé : la signature vaut autorisation. */
    public FichierMediaSigne servir(String fileName, long expire, String signature) {
        if (!liens.valide(LIEN_BASE, fileName, expire, signature)) {
            throw new ResourceNotFoundException("Lien invalide ou expiré.");
        }
        return new FichierMediaSigne(fileName, stockage.load(fileName), stockage.contentType(fileName),
                liens.secondesRestantes(expire));
    }
}
