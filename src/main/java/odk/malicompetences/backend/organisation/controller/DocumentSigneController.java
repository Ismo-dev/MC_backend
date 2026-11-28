package odk.malicompetences.backend.organisation.controller;

import odk.malicompetences.backend.organisation.dto.DocumentDtos.FichierSigne;
import odk.malicompetences.backend.organisation.service.OrganisationDocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Justificatifs servis par URL signée temporaire, sans session (cahier des charges v2.0, §5). */
@RestController
public class DocumentSigneController {

    private final OrganisationDocumentService service;

    public DocumentSigneController(OrganisationDocumentService service) {
        this.service = service;
    }

    @GetMapping(OrganisationDocumentService.LIEN_BASE + "{documentId}")
    public ResponseEntity<byte[]> servir(@PathVariable UUID documentId, @RequestParam long expire,
                                         @RequestParam String signature) {
        FichierSigne f = service.lireParLienSigne(documentId, expire, signature);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.fichier().typeContenu()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(f.fichier().nom(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=" + f.secondesRestantes())
                .body(f.fichier().contenu());
    }
}
