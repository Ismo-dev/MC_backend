package odk.malicompetences.backend.competence.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.competence.dto.DomeDtos.NoeudDome;
import odk.malicompetences.backend.competence.dto.DomeDtos.NoeudDomeRequest;
import odk.malicompetences.backend.competence.service.DomeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Référentiel DOME (cahier des charges v2.0, §2.1). Lecture libre (portail public, autocomplétion du mobile,
 * mise en cache hors-ligne) ; modification réservée à l'administration.
 */
@RestController
public class DomeController {

    private final DomeService service;

    public DomeController(DomeService service) {
        this.service = service;
    }

    /** Niveaux 1 (sans parentId) ou enfants d'un nœud. */
    @GetMapping("/api/v1/dome/noeuds")
    public List<NoeudDome> enfants(@RequestParam(required = false) UUID parentId) {
        return service.enfants(parentId);
    }

    @GetMapping("/api/v1/dome/noeuds/{id}")
    public NoeudDome lire(@PathVariable UUID id) {
        return service.lire(id);
    }

    /** Autocomplétion ; niveaux 4 et 5 par défaut (ceux que l'on déclare). */
    @GetMapping("/api/v1/dome/recherche")
    public List<NoeudDome> rechercher(@RequestParam String q, @RequestParam(required = false) Set<Integer> niveaux) {
        return service.rechercher(q, niveaux);
    }

    @PostMapping("/api/v1/admin/dome/noeuds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public NoeudDome creer(@Valid @RequestBody NoeudDomeRequest request) {
        return service.creer(request);
    }

    @PutMapping("/api/v1/admin/dome/noeuds/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public NoeudDome modifier(@PathVariable UUID id, @Valid @RequestBody NoeudDomeRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/api/v1/admin/dome/noeuds/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public void supprimer(@PathVariable UUID id) {
        service.supprimer(id);
    }
}
