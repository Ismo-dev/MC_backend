package odk.malicompetences.backend.talent.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.talent.dto.ProximiteDtos.ArtisanProche;
import odk.malicompetences.backend.talent.dto.ProximiteDtos.ContactArtisan;
import odk.malicompetences.backend.talent.service.ProximiteService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Recherche de proximité (cahier des charges v2.0, §4.4 — talent:search_proximity). */
@RestController
@RequestMapping("/api/v1/talents/proximite")
@PreAuthorize("hasAuthority('talent:search_proximity')")
public class ProximiteController {

    private final ProximiteService service;

    public ProximiteController(ProximiteService service) {
        this.service = service;
    }

    /** Artisans vérifiés de la commune (ceux du quartier d'abord), éventuellement pour une compétence DOME. */
    @GetMapping
    public List<ArtisanProche> rechercher(@RequestParam UUID communeId, @RequestParam(required = false) UUID quartierId,
                                          @RequestParam(required = false) UUID domeId, @UtilisateurConnecte UUID moi) {
        return service.rechercher(communeId, quartierId, domeId, moi);
    }

    /** Coordonnées de l'artisan (consultation tracée et limitée par jour). */
    @PostMapping("/{citoyenId}/contact")
    public ResponseEntity<ContactArtisan> contacter(@PathVariable UUID citoyenId, @UtilisateurConnecte UUID moi) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(service.contacter(citoyenId, moi));
    }

}
