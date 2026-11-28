package odk.malicompetences.backend.territoire.controller;

import odk.malicompetences.backend.territoire.dto.TerritoireRequest;
import odk.malicompetences.backend.territoire.dto.TerritoireResponse;
import odk.malicompetences.backend.territoire.service.TerritoireService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/regions")
public class TerritoireController {

    private final TerritoireService service;

    public TerritoireController(TerritoireService service) {
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TerritoireResponse creer(@Valid @RequestBody TerritoireRequest request) {
        return service.creerRegion(request);
    }

    @GetMapping
    public List<TerritoireResponse> lister() {
        return service.listerToutes();
    }

    @GetMapping("/{id}")
    public TerritoireResponse trouverParId(@PathVariable UUID id) {
        return service.trouverParId(id);
    }

    /** Cercles d'une région (le district de Bamako n'en a pas). */
    @GetMapping("/{id}/cercles")
    public List<TerritoireResponse> cercles(@PathVariable UUID id) {
        return service.listerCercles(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @PutMapping("/{id}")
    public TerritoireResponse modifier(@PathVariable UUID id, @Valid @RequestBody TerritoireRequest request) {
        return service.modifierRegion(id, request);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable UUID id) {
        service.supprimerRegion(id);
    }
}
