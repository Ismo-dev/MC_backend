package odk.malicompetences.backend.besoin.controller;

import odk.malicompetences.backend.besoin.dto.OrganisationDashboard;

import odk.malicompetences.backend.besoin.service.BesoinCompetenceService;
import odk.malicompetences.backend.besoin.dto.BesoinRequest;
import odk.malicompetences.backend.besoin.dto.BesoinResponse;


import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/besoins")
public class BesoinController {

    private final BesoinCompetenceService service;

    public BesoinController(BesoinCompetenceService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('need:create_manage')")
    public List<BesoinResponse> lister() {
        return service.listerPourMoi();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public BesoinResponse lire(@PathVariable UUID id) {
        return service.lirePourMoi(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('need:create_manage')")
    public BesoinResponse creer(@Valid @RequestBody BesoinRequest request) {
        return service.creerBesoin(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public BesoinResponse modifier(@PathVariable UUID id, @Valid @RequestBody BesoinRequest request) {
        return service.modifierBesoin(id, request);
    }

    @PatchMapping("/{id}/cloture")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public BesoinResponse cloturer(@PathVariable UUID id) {
        return service.cloturerBesoin(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public void supprimer(@PathVariable UUID id) {
        service.supprimerBesoin(id);
    }

    @GetMapping("/me/tableau-de-bord")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public OrganisationDashboard dashboard() {
        return service.tableauDeBord();
    }
}
