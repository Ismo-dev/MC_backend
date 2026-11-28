package odk.malicompetences.backend.competence.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.FicheMetierRequest;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.FicheMetierResponse;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.RapportImportDome;
import odk.malicompetences.backend.competence.service.FicheMetierService;
import odk.malicompetences.backend.competence.service.ImportDomeService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * Fiches emploi / métier du DOME et import du référentiel officiel de l'ANPE (décision D1).
 * Lecture publique des fiches publiées ; saisie et import réservés à l'administration.
 */
@RestController
public class FicheMetierController {

    private final FicheMetierService fiches;
    private final ImportDomeService imports;

    public FicheMetierController(FicheMetierService fiches, ImportDomeService imports) {
        this.fiches = fiches;
        this.imports = imports;
    }

    /** Fiche d'un métier par son code DOME (ex. /api/v1/dome/fiches/12020105). */
    @GetMapping("/api/v1/dome/fiches/{codeDome}")
    public FicheMetierResponse lire(@PathVariable String codeDome) {
        return fiches.lire(codeDome);
    }

    @PutMapping("/api/v1/admin/dome/fiches/{metierId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public FicheMetierResponse enregistrer(@PathVariable UUID metierId, @Valid @RequestBody FicheMetierRequest request) {
        return fiches.enregistrer(metierId, request);
    }

    /** Import du fichier DOME (CSV ou .xlsx) ; {@code simulation=true} contrôle sans rien enregistrer. */
    @PostMapping(value = "/api/v1/admin/dome/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public RapportImportDome importer(@RequestParam("fichier") MultipartFile fichier,
                                      @RequestParam(defaultValue = "false") boolean simulation) {
        return imports.importer(fichier, simulation);
    }

    @GetMapping("/api/v1/admin/dome/import/modele.csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<byte[]> modele() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("modele-dome.csv").build().toString())
                .body(imports.modeleCsv());
    }
}
