package odk.malicompetences.backend.portfolio.controller;

import odk.malicompetences.backend.common.dto.LienSigne;
import odk.malicompetences.backend.portfolio.service.MediaSigneService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Accès aux médias : uniquement par lien signé temporaire, après contrôle d'accès. */
@RestController
@RequestMapping("/api/v1/portfolio-medias")
public class PortfolioMediaFileController {

    private final MediaSigneService service;

    public PortfolioMediaFileController(MediaSigneService service) {
        this.service = service;
    }

    /** Lien signé temporaire vers le fichier (à placer dans une balise image ou à ouvrir). */
    @GetMapping("/{fileName:.+}/lien-signe")
    public LienSigne lienSigne(@PathVariable String fileName) {
        return service.lienSigne(fileName);
    }

    /** Compatibilité : l'ancienne adresse redirige vers un lien signé. */
    @GetMapping("/{fileName:.+}")
    public ResponseEntity<Void> get(@PathVariable String fileName) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, service.lienSigne(fileName).url())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .build();
    }
}
