package odk.malicompetences.backend.evaluateur.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.evaluateur.dto.DesignationEvaluateurRequest;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurCentreResponse;
import odk.malicompetences.backend.evaluateur.dto.ModifierActivationEvaluateurRequest;
import odk.malicompetences.backend.evaluateur.service.EvaluateurService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Évaluateurs d'un centre, gérés par son administrateur. */
@RestController
@RequestMapping("/api/v1/centres/{centreId}/evaluateurs")
@PreAuthorize("hasRole('CENTRE_ADMIN')")
public class CentreAdminEvaluateurController {

    private final EvaluateurService service;

    public CentreAdminEvaluateurController(EvaluateurService service) {
        this.service = service;
    }

    @PostMapping
    public EvaluateurCentreResponse designer(@PathVariable UUID centreId, @Valid @RequestBody DesignationEvaluateurRequest request) {
        return service.designerDansCentre(centreId, request);
    }

    @GetMapping
    public List<EvaluateurCentreResponse> lister(@PathVariable UUID centreId) {
        return service.listerPourCentre(centreId);
    }

    @PatchMapping("/{citoyenId}/activation")
    public EvaluateurCentreResponse modifierActivation(@PathVariable UUID centreId, @PathVariable UUID citoyenId,
                                                       @Valid @RequestBody ModifierActivationEvaluateurRequest request) {
        return service.modifierActivation(centreId, citoyenId, request.actif());
    }
}
