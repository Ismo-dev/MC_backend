package odk.malicompetences.backend.evaluateur.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.evaluateur.dto.EvaluateurCentreResponse;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurDemandeResponse;
import odk.malicompetences.backend.evaluateur.service.EvaluateurService;

import jakarta.validation.Valid;
import odk.malicompetences.backend.validation.dto.ValidationRequest;
import odk.malicompetences.backend.validation.dto.ValidationResponse;
import odk.malicompetences.backend.validation.dto.ValidationStatutRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/evaluateur")
@PreAuthorize("hasAnyAuthority('profile:manage_own', 'skill:evaluate')")
public class EvaluateurController {
    private final EvaluateurService service;

    public EvaluateurController(EvaluateurService service) {
        this.service = service;
    }

    @PostMapping("/demandes")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public EvaluateurDemandeResponse creerDemande(@Valid @RequestBody ValidationRequest request, @UtilisateurConnecte String moi) {
        return service.creerDemande(request, moi);
    }

    @GetMapping("/mes-centres")
    public List<EvaluateurCentreResponse> mesCentres(@UtilisateurConnecte String moi) {
        return service.mesCentres(moi);
    }

    @GetMapping("/centres-disponibles")
    public List<odk.malicompetences.backend.centre.dto.CentreResponse> centresDisponibles(
            @UtilisateurConnecte String moi,
            @RequestParam(required = false) UUID citoyenCompetenceId) {
        // Avec la compétence : seuls les centres actifs, agréés et disposant d'un évaluateur habilité.
        return service.centresDisponibles(moi, citoyenCompetenceId);
    }

    @PreAuthorize("hasAuthority('skill:evaluate')")
    @GetMapping("/demandes")
    public List<EvaluateurDemandeResponse> demandes(@UtilisateurConnecte String moi) {
        return service.demandes(moi);
    }

    @PreAuthorize("hasAuthority('skill:evaluate')")
    @PatchMapping("/demandes/{id}/decision")
    public ValidationResponse decider(@PathVariable UUID id, @Valid @RequestBody ValidationStatutRequest r, @UtilisateurConnecte String moi) {
        return service.decider(id, r.statut(), r.commentaire(), r.niveauValide(), moi);
    }
}
