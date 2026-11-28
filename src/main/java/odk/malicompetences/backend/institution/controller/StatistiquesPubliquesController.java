package odk.malicompetences.backend.institution.controller;

import odk.malicompetences.backend.institution.service.InstitutionIndicateurService;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.StatistiquesPubliques;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Portail public (cahier des charges v2.0, §1 et §4.6) : offre, demande et écart nationaux par branche, famille ou
 * sous-famille DOME, sans connexion. Cellules de moins de 5 personnes masquées. Ouvert seulement quand l'espace
 * Institution est activé et sa recette de confidentialité validée.
 */
@RestController
@RequestMapping("/api/v1/public/statistiques")
public class StatistiquesPubliquesController {

    private final InstitutionIndicateurService service;

    public StatistiquesPubliquesController(InstitutionIndicateurService service) {
        this.service = service;
    }

    @GetMapping("/skills-gap")
    public StatistiquesPubliques skillsGap(@RequestParam(defaultValue = "1") int niveau,
                                           @RequestParam(required = false) UUID parentId) {
        return service.statistiquesPubliques(niveau, parentId);
    }
}
