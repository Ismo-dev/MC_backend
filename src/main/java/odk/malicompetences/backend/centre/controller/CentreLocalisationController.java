package odk.malicompetences.backend.centre.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import odk.malicompetences.backend.centre.dto.CommuneCentreDtos.CommuneCentreRequest;
import odk.malicompetences.backend.centre.dto.CommuneCentreDtos.CommuneCentreResponse;
import odk.malicompetences.backend.centre.service.CentreLocalisationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Commune d'un centre : le moteur de validation propose ainsi aux citoyens les centres proches d'eux. */
@RestController
@RequestMapping("/api/v1/centres/{centreId}/commune")
@Tag(name = "Centres", description = "Localisation des centres")
public class CentreLocalisationController {

    private final CentreLocalisationService service;

    public CentreLocalisationController(CentreLocalisationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Commune actuelle du centre")
    public CommuneCentreResponse lire(@PathVariable UUID centreId) {
        return service.lire(centreId);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Définit la commune du centre (administrateur national ou administrateur du centre)")
    public void definir(@PathVariable UUID centreId, @RequestBody CommuneCentreRequest request) {
        service.definir(centreId, request);
    }
}
