package odk.malicompetences.backend.competence.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.competence.dto.ReferentielAdminDtos.*;
import odk.malicompetences.backend.competence.service.ReferentielAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Écrans hérités secteur / métier / compétence (DOME provisoire, décision D1). */
@RestController
@RequestMapping("/api/v1/admin/referentiel")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class ReferentielAdminController {

    private final ReferentielAdminService service;

    public ReferentielAdminController(ReferentielAdminService service) {
        this.service = service;
    }

    @GetMapping("/secteurs")
    public List<SecteurResponse> secteurs() {
        return service.secteurs();
    }

    @PostMapping("/secteurs")
    @ResponseStatus(HttpStatus.CREATED)
    public SecteurResponse creerSecteur(@Valid @RequestBody SecteurRequest request) {
        return service.creerSecteur(request);
    }

    @PutMapping("/secteurs/{id}")
    public SecteurResponse modifierSecteur(@PathVariable UUID id, @Valid @RequestBody SecteurRequest request) {
        return service.modifierSecteur(id, request);
    }

    @DeleteMapping("/secteurs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerSecteur(@PathVariable UUID id) {
        service.supprimerSecteur(id);
    }

    @GetMapping("/metiers")
    public List<MetierResponse> metiers() {
        return service.metiers();
    }

    @PostMapping("/metiers")
    @ResponseStatus(HttpStatus.CREATED)
    public MetierResponse creerMetier(@Valid @RequestBody MetierRequest request) {
        return service.creerMetier(request);
    }

    @PutMapping("/metiers/{id}")
    public MetierResponse modifierMetier(@PathVariable UUID id, @Valid @RequestBody MetierRequest request) {
        return service.modifierMetier(id, request);
    }

    @DeleteMapping("/metiers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerMetier(@PathVariable UUID id) {
        service.supprimerMetier(id);
    }

    @GetMapping("/competences")
    public List<CompetenceAdminResponse> competences() {
        return service.competences();
    }

    @PostMapping("/competences")
    @ResponseStatus(HttpStatus.CREATED)
    public CompetenceAdminResponse creerCompetence(@Valid @RequestBody CompetenceAdminRequest request) {
        return service.creerCompetence(request);
    }

    @PutMapping("/competences/{id}")
    public CompetenceAdminResponse modifierCompetence(@PathVariable UUID id, @Valid @RequestBody CompetenceAdminRequest request) {
        return service.modifierCompetence(id, request);
    }

    @DeleteMapping("/competences/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerCompetence(@PathVariable UUID id) {
        service.supprimerCompetence(id);
    }
}
