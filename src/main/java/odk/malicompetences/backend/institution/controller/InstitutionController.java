package odk.malicompetences.backend.institution.controller;

import odk.malicompetences.backend.institution.dto.InstitutionDtos.CompetenceOption;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.FichierCsv;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.InstitutionDashboard;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.PeriodeOption;
import odk.malicompetences.backend.institution.dto.InstitutionIndicateurResponse;
import odk.malicompetences.backend.institution.service.InstitutionTableauDeBordService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Espace Institution : indicateurs agrégés et masqués. */
@RestController
@RequestMapping("/api/v1/institution")
@PreAuthorize("hasAuthority('analytics:view_macro')")
public class InstitutionController {

    private final InstitutionTableauDeBordService service;

    public InstitutionController(InstitutionTableauDeBordService service) {
        this.service = service;
    }

    @GetMapping("/skills-gap")
    public List<InstitutionIndicateurResponse> skillsGap(@RequestParam UUID competenceId,
                                                         @RequestParam(required = false) LocalDate periodeDebut,
                                                         @RequestParam(required = false) LocalDate periodeFin) {
        return service.skillsGap(competenceId, periodeDebut, periodeFin);
    }

    @GetMapping("/tableau-de-bord")
    public InstitutionDashboard tableauDeBord(@RequestParam UUID competenceId,
                                              @RequestParam(required = false) LocalDate periodeDebut,
                                              @RequestParam(required = false) LocalDate periodeFin) {
        return service.tableauDeBord(competenceId, periodeDebut, periodeFin);
    }

    @GetMapping("/competences")
    public List<CompetenceOption> competences(@RequestParam(required = false) Integer niveau) {
        return service.competences(niveau);
    }

    @GetMapping("/periodes")
    public List<PeriodeOption> periodes(@RequestParam UUID competenceId) {
        return service.periodes();
    }

    @GetMapping("/skills-gap/export")
    public ResponseEntity<ByteArrayResource> exporter(@RequestParam UUID competenceId,
                                                      @RequestParam(required = false) LocalDate periodeDebut,
                                                      @RequestParam(required = false) LocalDate periodeFin) {
        FichierCsv fichier = service.export(competenceId, periodeDebut, periodeFin);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fichier.nom())
                .cacheControl(CacheControl.noStore())
                .body(new ByteArrayResource(fichier.contenu()));
    }
}
