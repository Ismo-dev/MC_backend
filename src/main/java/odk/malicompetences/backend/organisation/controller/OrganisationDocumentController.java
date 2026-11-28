package odk.malicompetences.backend.organisation.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.organisation.dto.DocumentDtos.ExigenceType;
import odk.malicompetences.backend.organisation.dto.OrganisationDocumentResponse;
import odk.malicompetences.backend.organisation.dto.VerificationDocumentRequest;
import odk.malicompetences.backend.organisation.entity.TypeDocumentOrganisation;
import odk.malicompetences.backend.organisation.service.OrganisationDocumentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/** Pièces justificatives des organisations. */
@RestController
public class OrganisationDocumentController {

    private final OrganisationDocumentService service;

    public OrganisationDocumentController(OrganisationDocumentService service) {
        this.service = service;
    }

    /** Référentiel : types d'organisation et pièces exigées (public, utilisé par le formulaire d'inscription). */
    @GetMapping({"/api/v1/auth/organisations/exigences", "/api/v1/organisations/exigences"})
    public List<ExigenceType> exigences() {
        return service.exigences();
    }

    @GetMapping("/api/v1/organisations/me/documents")
    @PreAuthorize("hasRole('ORGANISATION')")
    public List<OrganisationDocumentResponse> mesDocuments() {
        return service.mesDocuments();
    }

    @PostMapping(path = "/api/v1/organisations/me/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ORGANISATION')")
    @ResponseStatus(HttpStatus.CREATED)
    public OrganisationDocumentResponse deposer(@RequestParam("type") TypeDocumentOrganisation type,
                                                @RequestPart("fichier") MultipartFile fichier) {
        return service.deposerPourMoi(type, fichier);
    }

    @DeleteMapping("/api/v1/organisations/me/documents/{documentId}")
    @PreAuthorize("hasRole('ORGANISATION')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable UUID documentId) {
        service.supprimerPourMoi(documentId);
    }

    @GetMapping("/api/v1/organisations/{id}/documents")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public List<OrganisationDocumentResponse> documentsOrganisation(@PathVariable UUID id) {
        return service.lister(id);
    }

    /** Justificatif : servi uniquement par URL signée temporaire (cahier des charges v2.0, §5). */
    @GetMapping("/api/v1/organisations/documents/{documentId}/fichier")
    @PreAuthorize("hasAnyRole('ORGANISATION', 'ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> fichier(@PathVariable UUID documentId) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, service.lienFichier(documentId))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .build();
    }

    @PreAuthorize("hasAuthority('system:accredit_org')")
    @PatchMapping("/api/v1/organisations/documents/{documentId}/verification")
    public OrganisationDocumentResponse verifier(@PathVariable UUID documentId,
                                                 @Valid @RequestBody VerificationDocumentRequest request) {
        return service.verifier(documentId, request);
    }
}
