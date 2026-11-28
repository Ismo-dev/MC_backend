package odk.malicompetences.backend.opportunite.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.opportunite.dto.CandidatureRequest;
import odk.malicompetences.backend.opportunite.dto.CandidatureResponse;
import odk.malicompetences.backend.opportunite.service.CandidatureService;
import odk.malicompetences.backend.opportunite.dto.CandidatureStatutRequest;
import odk.malicompetences.backend.opportunite.dto.OpportunitePourMoiResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Opportunités locales et candidatures. */
@RestController
public class CandidatureController {

    private final CandidatureService service;

    public CandidatureController(CandidatureService service) {
        this.service = service;
    }

    /** Opportunités pour le citoyen connecté : sa commune, puis sa région, puis le reste du Mali. */
    @GetMapping("/api/v1/opportunites/pour-moi")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    public List<OpportunitePourMoiResponse> pourMoi(@UtilisateurConnecte UUID moi) {
        return service.pourMoi(moi);
    }

    @PostMapping("/api/v1/opportunites/{id}/candidatures")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    @ResponseStatus(HttpStatus.CREATED)
    public CandidatureResponse postuler(@PathVariable UUID id, @Valid @RequestBody(required = false) CandidatureRequest request,
                                        @UtilisateurConnecte UUID moi) {
        return service.postuler(id, moi, request);
    }

    @GetMapping("/api/v1/opportunites/mes-candidatures")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    public List<CandidatureResponse> mesCandidatures(@UtilisateurConnecte UUID moi) {
        return service.mesCandidatures(moi);
    }

    @GetMapping("/api/v1/opportunites/{id}/candidatures")
    @PreAuthorize("hasAuthority('opportunity:publish') or hasRole('ADMIN')")
    public List<CandidatureResponse> candidatures(@PathVariable UUID id) {
        return service.candidaturesDe(id);
    }

    @PatchMapping("/api/v1/opportunites/candidatures/{candidatureId}/statut")
    @PreAuthorize("hasAuthority('opportunity:publish')")
    public CandidatureResponse changerStatut(@PathVariable UUID candidatureId, @Valid @RequestBody CandidatureStatutRequest request) {
        return service.changerStatut(candidatureId, request.statut());
    }
}
