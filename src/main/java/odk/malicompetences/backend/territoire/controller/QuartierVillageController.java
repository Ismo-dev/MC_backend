package odk.malicompetences.backend.territoire.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;
import odk.malicompetences.backend.common.security.AdministrateurConnecte;

import jakarta.validation.Valid;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.territoire.dto.QuartierVillageDtos.DecisionQuartierRequest;
import odk.malicompetences.backend.territoire.dto.QuartierVillageDtos.QuartierVillageRequest;
import odk.malicompetences.backend.territoire.dto.QuartierVillageDtos.QuartierVillageResponse;
import odk.malicompetences.backend.territoire.service.QuartierVillageService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Quartiers et villages d'une commune (cahier des charges v2.0, §2.2). */
@RestController
public class QuartierVillageController {

    private final QuartierVillageService service;

    public QuartierVillageController(QuartierVillageService service) {
        this.service = service;
    }

    /** Lecture publique (référentiel validé, mis en cache hors-ligne). */
    @GetMapping("/api/v1/communes/{communeId}/quartiers")
    public List<QuartierVillageResponse> lister(@PathVariable UUID communeId) {
        return service.listerValides(communeId);
    }

    /** L'administration ajoute au référentiel ; un citoyen propose son quartier ou village manquant. */
    @PostMapping("/api/v1/communes/{communeId}/quartiers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('profile:manage_own') or hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public QuartierVillageResponse ajouter(@PathVariable UUID communeId, @Valid @RequestBody QuartierVillageRequest request,
                                           @UtilisateurConnecte UUID moi, @AdministrateurConnecte boolean admin) {
        UUID auteur = moi;
        return service.ajouter(communeId, request.nom(), request.type(), auteur, admin);
    }

    @GetMapping("/api/v1/admin/quartiers/propositions")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public List<QuartierVillageResponse> propositions() {
        return service.propositions();
    }

    @PatchMapping("/api/v1/admin/quartiers/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public QuartierVillageResponse decider(@PathVariable UUID id, @Valid @RequestBody DecisionQuartierRequest request) {
        return service.decider(id, request.statut(), request.nom());
    }
}
