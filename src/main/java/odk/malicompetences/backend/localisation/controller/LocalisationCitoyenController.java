package odk.malicompetences.backend.localisation.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.localisation.service.LocalisationCitoyenService;

import jakarta.validation.Valid;
import odk.malicompetences.backend.localisation.dto.LocalisationDtos.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Commune de référence du citoyen connecté : déclaration, consentement GPS, détection ponctuelle. */
@RestController
@PreAuthorize("hasRole('CITOYEN')")
@RequestMapping("/api/v1/citoyens/me/localisation")
public class LocalisationCitoyenController {

    private final LocalisationCitoyenService service;

    public LocalisationCitoyenController(LocalisationCitoyenService service) {
        this.service = service;
    }

    @GetMapping
    public MaLocalisation lire(@UtilisateurConnecte UUID moi) {
        return service.lire(moi);
    }

    @PutMapping
    public MaLocalisation declarer(@UtilisateurConnecte UUID moi, @Valid @RequestBody DeclarationCommune request) {
        return service.declarer(moi, request.communeId());
    }

    @PutMapping("/consentement")
    public MaLocalisation consentement(@UtilisateurConnecte UUID moi, @Valid @RequestBody Consentement request) {
        return service.consentement(moi, request.consenti());
    }

    /** La position est utilisée pour cette seule requête puis oubliée. */
    @PostMapping("/detection")
    public Detection detecter(@UtilisateurConnecte UUID moi, @Valid @RequestBody PositionPonctuelle position) {
        return service.detecter(moi, position);
    }

    @PostMapping("/suggestions/{id}/accepter")
    public MaLocalisation accepter(@UtilisateurConnecte UUID moi, @PathVariable UUID id) {
        return service.accepter(moi, id);
    }

    @PostMapping("/suggestions/{id}/refuser")
    public MaLocalisation refuser(@UtilisateurConnecte UUID moi, @PathVariable UUID id) {
        return service.refuser(moi, id);
    }

}
