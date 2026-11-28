package odk.malicompetences.backend.institution.controller;

import odk.malicompetences.backend.institution.dto.InstitutionDtos.TerritoireIndicateursResponse;
import odk.malicompetences.backend.institution.entity.MesureTerritoriale;
import odk.malicompetences.backend.institution.service.InstitutionTableauDeBordService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/** Contrat agrégé pour la carte choroplèthe. La jointure frontend doit utiliser regionCode. */
@RestController
@RequestMapping("/api/v1/territoires/indicateurs")
@PreAuthorize("hasAuthority('analytics:view_macro')")
public class TerritoireIndicateurController {

    private final InstitutionTableauDeBordService service;

    public TerritoireIndicateurController(InstitutionTableauDeBordService service) {
        this.service = service;
    }

    @GetMapping
    public TerritoireIndicateursResponse lister(@RequestParam UUID competenceId,
                                                @RequestParam(required = false) LocalDate periodeDebut,
                                                @RequestParam(required = false) LocalDate periodeFin,
                                                @RequestParam(defaultValue = "ECART") MesureTerritoriale mesure) {
        return service.carte(competenceId, periodeDebut, periodeFin, mesure);
    }
}
