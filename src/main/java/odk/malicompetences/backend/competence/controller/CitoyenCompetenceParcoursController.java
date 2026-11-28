package odk.malicompetences.backend.competence.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.competence.dto.CitoyenCompetenceResponse;
import odk.malicompetences.backend.competence.service.CitoyenCompetenceService;
import odk.malicompetences.backend.competence.dto.ParcoursCompetenceRequest;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Secteur formel / informel d'une compétence du citoyen connecté. */
@RestController
@PreAuthorize("hasRole('CITOYEN')")
public class CitoyenCompetenceParcoursController {

    private final CitoyenCompetenceService service;

    public CitoyenCompetenceParcoursController(CitoyenCompetenceService service) {
        this.service = service;
    }

    @PatchMapping("/api/v1/citoyen-competences/{id}/parcours")
    public CitoyenCompetenceResponse definirParcours(
            @PathVariable UUID id,
            @Valid @RequestBody ParcoursCompetenceRequest request,
            @UtilisateurConnecte UUID moi
    ) {
        return service.definirParcours(id, moi, request.parcours());
    }
}
