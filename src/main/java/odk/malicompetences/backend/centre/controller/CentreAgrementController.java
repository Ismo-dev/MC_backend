package odk.malicompetences.backend.centre.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.centre.dto.AgrementDtos.AgrementRequest;
import odk.malicompetences.backend.centre.dto.AgrementDtos.AgrementResponse;
import odk.malicompetences.backend.centre.dto.AgrementDtos.HabilitationRequest;
import odk.malicompetences.backend.centre.dto.AgrementDtos.HabilitationResponse;
import odk.malicompetences.backend.centre.service.AgrementCentreService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Agrément des centres et habilitations des évaluateurs. */
@RestController
public class CentreAgrementController {

    private final AgrementCentreService service;

    public CentreAgrementController(AgrementCentreService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/admin/centres/{id}/agrement")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','CENTRE_ADMIN')")
    public AgrementResponse lireAgrement(@PathVariable UUID id) {
        return service.lireAgrement(id);
    }

    @PreAuthorize("hasAuthority('system:accredit_org')")
    @PutMapping("/api/v1/admin/centres/{id}/agrement")
    public AgrementResponse modifierAgrement(@PathVariable UUID id, @Valid @RequestBody AgrementRequest request) {
        return service.modifierAgrement(id, request);
    }

    @GetMapping("/api/v1/centres/{centreId}/evaluateurs/{citoyenId}/habilitation")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','CENTRE_ADMIN')")
    public HabilitationResponse lireHabilitation(@PathVariable UUID centreId, @PathVariable UUID citoyenId) {
        return service.lireHabilitation(centreId, citoyenId);
    }

    @PutMapping("/api/v1/centres/{centreId}/evaluateurs/{citoyenId}/habilitation")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','CENTRE_ADMIN')")
    public HabilitationResponse modifierHabilitation(@PathVariable UUID centreId, @PathVariable UUID citoyenId,
                                                     @RequestBody HabilitationRequest request) {
        return service.modifierHabilitation(centreId, citoyenId, request);
    }
}
