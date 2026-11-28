package odk.malicompetences.backend.contestation.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.contestation.service.ContestationService;

import jakarta.validation.Valid;
import odk.malicompetences.backend.contestation.dto.ContestationDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class ContestationController {

    private final ContestationService service;

    public ContestationController(ContestationService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/citoyens/me/contestations")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    @ResponseStatus(HttpStatus.CREATED)
    public ContestationResponse creer(@UtilisateurConnecte UUID moi, @Valid @RequestBody NouvelleContestation request) {
        return service.creer(moi, request);
    }

    @GetMapping("/api/v1/citoyens/me/contestations")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    public List<ContestationResponse> mesContestations(@UtilisateurConnecte UUID moi) {
        return service.mesContestations(moi);
    }

    @GetMapping("/api/v1/admin/contestations")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<ContestationResponse> lister(@RequestParam(defaultValue = "true") boolean enCours) {
        return service.lister(enCours);
    }

    @PatchMapping("/api/v1/admin/contestations/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ContestationResponse traiter(@PathVariable UUID id, @Valid @RequestBody Traitement request, @UtilisateurConnecte UUID moi) {
        return service.traiter(id, request, moi);
    }

}
