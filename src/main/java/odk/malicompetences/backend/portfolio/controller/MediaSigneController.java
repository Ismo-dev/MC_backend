package odk.malicompetences.backend.portfolio.controller;

import odk.malicompetences.backend.portfolio.dto.FichierMediaSigne;
import odk.malicompetences.backend.portfolio.service.MediaSigneService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Médias servis par URL signée temporaire, sans session (cahier des charges v2.0, §5). */
@RestController
public class MediaSigneController {

    private final MediaSigneService service;

    public MediaSigneController(MediaSigneService service) {
        this.service = service;
    }

    @GetMapping(MediaSigneService.LIEN_BASE + "{fileName:.+}")
    public ResponseEntity<Resource> servir(@PathVariable String fileName, @RequestParam long expire,
                                           @RequestParam String signature) {
        FichierMediaSigne f = service.servir(fileName, expire, signature);
        return ResponseEntity.ok()
                .contentType(f.typeContenu())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(f.nom()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=" + f.secondesRestantes())
                .body(f.contenu());
    }
}
