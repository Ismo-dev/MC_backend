package odk.malicompetences.backend.opportunite.controller;

import odk.malicompetences.backend.opportunite.service.CandidatureService;
import odk.malicompetences.backend.opportunite.dto.OpportuniteRequest;
import odk.malicompetences.backend.opportunite.dto.OpportuniteResponse;
import odk.malicompetences.backend.opportunite.service.OpportuniteService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/opportunites")
public class OpportuniteController {

    private final OpportuniteService service;
    private final CandidatureService candidatures;

    public OpportuniteController(OpportuniteService service, CandidatureService candidatures) {
        this.service = service;
        this.candidatures = candidatures;
    }

    /**
     * Lecture publique : seulement les opportunités visibles, filtrables par région, secteur et type.
     * Les annonces nationales ou sans secteur visé restent dans tous les résultats.
     */
    @GetMapping
    public List<OpportuniteResponse> lister(@RequestParam(required = false) UUID regionId,
                                            @RequestParam(required = false) UUID secteurId,
                                            @RequestParam(required = false) odk.malicompetences.backend.opportunite.entity.TypeOpportunite type) {
        return service.listerVisibles(regionId, secteurId, type);
    }

    /** Lecture publique : les brouillons, archives et annonces expirées restent masqués. */
    @GetMapping("/{id}")
    public OpportuniteResponse trouverParId(@PathVariable UUID id) {
        return service.trouverParId(id);
    }

    /** Liste complète pour l'administration, y compris les brouillons et archives. */
    @GetMapping("/gestion")
    @PreAuthorize("hasAuthority('opportunity:publish')")
    public List<OpportuniteResponse> listerPourGestion() {
        return service.listerPourGestion();
    }

    @GetMapping("/gestion/{id}")
    @PreAuthorize("hasAuthority('opportunity:publish')")
    public OpportuniteResponse trouverPourGestion(@PathVariable UUID id) {
        return service.trouverPourGestion(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('opportunity:publish')")
    public OpportuniteResponse creer(@Valid @RequestBody OpportuniteRequest request) {
        OpportuniteResponse created = service.creerOpportunite(request);
        candidatures.diffuser(created.id()); // alerte les citoyens de la localité si l'opportunité est publiée
        return created;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('opportunity:publish')")
    public OpportuniteResponse modifier(@PathVariable UUID id, @Valid @RequestBody OpportuniteRequest request) {
        OpportuniteResponse updated = service.modifierOpportunite(id, request);
        candidatures.diffuser(id);
        return updated;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('opportunity:publish')")
    public void supprimer(@PathVariable UUID id) {
        service.supprimerOpportunite(id);
    }
}
