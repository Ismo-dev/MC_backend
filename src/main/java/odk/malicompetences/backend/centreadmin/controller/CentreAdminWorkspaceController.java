package odk.malicompetences.backend.centreadmin.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.centreadmin.dto.CentreAdminCentreResponse;
import odk.malicompetences.backend.centreadmin.dto.CitoyenCandidatEvaluateurResponse;
import odk.malicompetences.backend.centreadmin.dto.DesignationEvaluateurCentreRequest;
import odk.malicompetences.backend.centreadmin.service.CentreAdminEspaceService;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurCentreResponse;
import odk.malicompetences.backend.evaluateur.dto.ModifierActivationEvaluateurRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Espace de l'administrateur de centre. */
@RestController
@RequestMapping("/api/v1/centre-admin")
@PreAuthorize("hasRole('CENTRE_ADMIN')")
public class CentreAdminWorkspaceController {

    private final CentreAdminEspaceService service;

    public CentreAdminWorkspaceController(CentreAdminEspaceService service) {
        this.service = service;
    }

    @GetMapping("/mon-centre")
    public CentreAdminCentreResponse monCentre() {
        return service.monCentre();
    }

    @GetMapping("/citoyens")
    public List<CitoyenCandidatEvaluateurResponse> citoyens() {
        return service.candidats();
    }

    @GetMapping("/evaluateurs")
    public List<EvaluateurCentreResponse> evaluateurs() {
        return service.evaluateurs();
    }

    @PostMapping("/evaluateurs")
    public EvaluateurCentreResponse designer(@Valid @RequestBody DesignationEvaluateurCentreRequest request) {
        return service.designer(request);
    }

    @PatchMapping("/evaluateurs/{citoyenId}/activation")
    public EvaluateurCentreResponse modifierActivation(@PathVariable UUID citoyenId,
                                                       @Valid @RequestBody ModifierActivationEvaluateurRequest request) {
        return service.modifierActivation(citoyenId, request);
    }
}
