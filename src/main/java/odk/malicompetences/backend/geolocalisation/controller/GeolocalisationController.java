package odk.malicompetences.backend.geolocalisation.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;
import odk.malicompetences.backend.common.security.AdministrateurConnecte;

import odk.malicompetences.backend.geolocalisation.dto.CarteGeneraleResponse;
import odk.malicompetences.backend.geolocalisation.dto.CarteTalentsResponse;
import odk.malicompetences.backend.geolocalisation.service.GeolocalisationService;
import odk.malicompetences.backend.geolocalisation.dto.PositionRequest;
import odk.malicompetences.backend.geolocalisation.dto.PositionResponse;

import odk.malicompetences.backend.common.security.Acces;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Géolocalisation des citoyens et des organisations, et carte des talents d'une demande. */
@RestController
public class GeolocalisationController {

    private final GeolocalisationService service;

    public GeolocalisationController(GeolocalisationService service) {
        this.service = service;
    }

    // ----- Carte du Mali : tous les talents par localité (web) -----

    @GetMapping("/api/v1/talents/carte")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public CarteGeneraleResponse carteTalentsMali(
            @RequestParam(required = false) UUID competenceId,
            @RequestParam(required = false) UUID metierId,
            @RequestParam(required = false) UUID regionId,
            @RequestParam(required = false) String disponibilite,
            @RequestParam(required = false) String q
    ) {
        return service.carteGenerale(new odk.malicompetences.backend.talent.dto.TalentFiltres(
                null, null, null, disponibilite, q, competenceId, metierId, regionId, null, null));
    }

    // Citoyen : plus aucune position n'est enregistrée. Voir LocalisationCitoyenController
    // (commune de référence, consentement, détection ponctuelle et confirmation).

    // ----- Organisation connectée (web) -----

    @GetMapping("/api/v1/organisations/me/position")
    @PreAuthorize("hasRole('ORGANISATION')")
    public PositionResponse maPositionOrganisation(@UtilisateurConnecte UUID moi) {
        return service.positionOrganisation(moi);
    }

    @PutMapping("/api/v1/organisations/me/position")
    @PreAuthorize("hasRole('ORGANISATION')")
    public PositionResponse definirPositionOrganisation(@UtilisateurConnecte UUID moi, @Valid @RequestBody PositionRequest request) {
        return service.definirPositionOrganisation(moi, request);
    }

    @DeleteMapping("/api/v1/organisations/me/position")
    @PreAuthorize("hasRole('ORGANISATION')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void effacerPositionOrganisation(@UtilisateurConnecte UUID moi) {
        service.effacerPositionOrganisation(moi);
    }

    // ----- Demande (besoin) : lieu et carte des talents -----

    @PutMapping("/api/v1/besoins/{id}/position")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public CarteTalentsResponse.LieuDemande definirLieuBesoin(@PathVariable UUID id, @UtilisateurConnecte UUID moi, @AdministrateurConnecte boolean admin,
                                                              @Valid @RequestBody PositionRequest request) {
        return service.definirLieuBesoin(id, request, moi, admin);
    }

    @DeleteMapping("/api/v1/besoins/{id}/position")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public CarteTalentsResponse.LieuDemande effacerLieuBesoin(@PathVariable UUID id, @UtilisateurConnecte UUID moi, @AdministrateurConnecte boolean admin) {
        return service.effacerLieuBesoin(id, moi, admin);
    }

    @GetMapping("/api/v1/besoins/{id}/carte-talents")
    @PreAuthorize("hasAuthority('need:create_manage')")
    public CarteTalentsResponse carteTalents(@PathVariable UUID id, @UtilisateurConnecte UUID moi, @AdministrateurConnecte boolean admin) {
        return service.carteTalents(id, moi, admin);
    }


}
