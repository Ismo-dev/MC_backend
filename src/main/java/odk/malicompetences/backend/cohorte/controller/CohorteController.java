package odk.malicompetences.backend.cohorte.controller;

import odk.malicompetences.backend.cohorte.dto.CohorteDtos.CohorteResponse;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.MembreResponse;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.ParametresCohorte;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.RapportImport;
import odk.malicompetences.backend.cohorte.service.CohorteService;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Enrôlement par cohortes (cahier des charges v2.0, cohort:bulk_import) : une organisation accréditée importe
 * les travailleurs/apprenants qu'elle a formés et certifiés (CSV ou Excel).
 */
@RestController
@RequestMapping("/api/v1/cohortes")
public class CohorteController {

    private final CohorteService service;

    public CohorteController(CohorteService service) {
        this.service = service;
    }

    /** {@code simulation=true} : compte rendu sans rien enregistrer (200) ; sinon import (201). */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('cohort:bulk_import')")
    public ResponseEntity<RapportImport> importer(
            @RequestParam("fichier") MultipartFile fichier,
            @RequestParam("competenceId") UUID competenceId,
            @RequestParam("intitule") String intitule,
            @RequestParam("niveau") NiveauCompetence niveau,
            @RequestParam(value = "dateFormation", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFormation,
            @RequestParam(value = "dateExpiration", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateExpiration,
            @RequestParam(value = "simulation", defaultValue = "false") boolean simulation) {
        RapportImport rapport = service.importer(fichier,
                new ParametresCohorte(competenceId, intitule, niveau, dateFormation, dateExpiration), simulation);
        return ResponseEntity.status(simulation ? HttpStatus.OK : HttpStatus.CREATED).body(rapport);
    }

    @GetMapping("/modele.csv")
    @PreAuthorize("hasAuthority('cohort:bulk_import')")
    public ResponseEntity<byte[]> modele() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("modele-cohorte.csv").build().toString())
                .body(service.modeleCsv());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('cohort:bulk_import') or hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public List<CohorteResponse> lister() {
        return service.lister();
    }

    @GetMapping("/{id}/membres")
    @PreAuthorize("hasAuthority('cohort:bulk_import') or hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public List<MembreResponse> membres(@PathVariable UUID id) {
        return service.membres(id);
    }

    @PostMapping("/{id}/membres/{citoyenId}/code-activation")
    @PreAuthorize("hasAuthority('cohort:bulk_import') or hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renvoyerCode(@PathVariable UUID id, @PathVariable UUID citoyenId) {
        service.renvoyerCodeActivation(id, citoyenId);
    }
}
