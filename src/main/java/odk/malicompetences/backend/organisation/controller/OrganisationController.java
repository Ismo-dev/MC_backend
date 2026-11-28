package odk.malicompetences.backend.organisation.controller;

import odk.malicompetences.backend.besoin.dto.OrganisationDashboard;
import odk.malicompetences.backend.besoin.service.BesoinCompetenceService;

import odk.malicompetences.backend.organisation.dto.OrganisationProfilRequest;
import odk.malicompetences.backend.organisation.dto.OrganisationRequest;
import odk.malicompetences.backend.organisation.dto.OrganisationResponse;
import odk.malicompetences.backend.organisation.service.OrganisationService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organisations")
public class OrganisationController {

    private final OrganisationService service;
    private final BesoinCompetenceService besoins;

    public OrganisationController(OrganisationService service, BesoinCompetenceService besoins) {
        this.service = service;
        this.besoins = besoins;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganisationResponse creer(@Valid @RequestBody OrganisationRequest request) {
        return service.creerOrganisation(request);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @GetMapping
    public List<OrganisationResponse> lister() {
        return service.listerToutes();
    }

    @PreAuthorize("#id.toString() == authentication.name or hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @GetMapping("/{id}")
    public OrganisationResponse trouverParId(@PathVariable UUID id) {
        return service.trouverParId(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @PutMapping("/{id}")
    public OrganisationResponse modifier(@PathVariable UUID id, @Valid @RequestBody OrganisationRequest request) {
        return service.modifierOrganisation(id, request);
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable UUID id) {
        service.supprimerOrganisation(id);
    }

    @GetMapping("/me/tableau-de-bord")
    @PreAuthorize("hasRole('ORGANISATION')")
    public OrganisationDashboard tableauDeBord() {
        return besoins.tableauDeBord();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('ORGANISATION')")
    public OrganisationResponse monProfil() {
        return service.monProfil();
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('ORGANISATION')")
    public OrganisationResponse modifierMonProfil(@Valid @RequestBody OrganisationProfilRequest request) {
        return service.modifierMonProfil(request);
    }
}
