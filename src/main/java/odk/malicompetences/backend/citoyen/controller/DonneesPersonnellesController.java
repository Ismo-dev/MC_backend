package odk.malicompetences.backend.citoyen.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import jakarta.validation.Valid;
import odk.malicompetences.backend.citoyen.dto.DonneesPersonnellesDtos.ExportDonnees;
import odk.malicompetences.backend.citoyen.dto.DonneesPersonnellesDtos.SuppressionCompteRequest;
import odk.malicompetences.backend.citoyen.service.DonneesPersonnellesService;
import odk.malicompetences.backend.common.security.Acces;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Droits d'accès et d'effacement du citoyen sur ses données (conformité APDP, cahier des charges v2.0, §5). */
@RestController
@RequestMapping("/api/v1/citoyens/me")
@PreAuthorize("hasAuthority('profile:manage_own')")
public class DonneesPersonnellesController {

    private final DonneesPersonnellesService service;

    public DonneesPersonnellesController(DonneesPersonnellesService service) {
        this.service = service;
    }

    /** Toutes mes données, en un document JSON téléchargeable. */
    @GetMapping("/donnees")
    public ResponseEntity<ExportDonnees> exporter(@UtilisateurConnecte UUID moi) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("mes-donnees-malicompetences.json").build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(service.exporter(moi));
    }

    /** Suppression définitive de mon compte (anonymisation), confirmée par mon mot de passe. */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@Valid @RequestBody SuppressionCompteRequest request, @UtilisateurConnecte UUID moi) {
        service.anonymiser(moi, request.motDePasse());
    }

}
