package odk.malicompetences.backend.institution.controller;

import odk.malicompetences.backend.institution.dto.InstitutionDtos.SkillsGapCalcule;
import odk.malicompetences.backend.institution.service.SkillsGapAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Skills-gap de l'administration (vue interne, non masquée). Agrégation DOME : {@code niveau=1} par branche,
 * 2 par famille, 3 par sous-famille, 4 par métier ; sans niveau, par compétence déclarée.
 */
@RestController
@RequestMapping("/api/v1/indicateurs/skills-gap")
@PreAuthorize("hasAuthority('analytics:view_macro')")
public class SkillsGapController {

    private final SkillsGapAdminService service;

    public SkillsGapController(SkillsGapAdminService service) {
        this.service = service;
    }

    @GetMapping
    public SkillsGapCalcule calculer(@RequestParam(required = false) UUID competenceId,
                                     @RequestParam(required = false) Integer niveau,
                                     @RequestParam(required = false) UUID noeudId) {
        return service.calculer(niveau, noeudId != null ? noeudId : competenceId);
    }
}
