package odk.malicompetences.backend.auth.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.auth.dto.CodeConsentementRequest;
import odk.malicompetences.backend.auth.dto.EnrolementAssisteResponse;
import odk.malicompetences.backend.auth.dto.InscriptionAssisteeRequest;
import odk.malicompetences.backend.auth.service.EnrolementAgentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Enrôlement assisté par un agent de terrain, validé par code de consentement. */
@RestController
@RequestMapping("/api/v1/agent/inscriptions")
@PreAuthorize("hasAuthority('agent:assisted_signup')")
public class InscriptionAssisteeController {

    private final EnrolementAgentService service;

    public InscriptionAssisteeController(EnrolementAgentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrolementAssisteResponse inscrire(@Valid @RequestBody InscriptionAssisteeRequest request) {
        return service.inscrire(request);
    }

    @PostMapping("/{utilisateurId}/consentement")
    public EnrolementAssisteResponse confirmer(@PathVariable UUID utilisateurId,
                                               @Valid @RequestBody CodeConsentementRequest request) {
        return service.confirmer(utilisateurId, request.code());
    }

    @PostMapping("/{utilisateurId}/consentement/renvoi")
    public EnrolementAssisteResponse renvoyer(@PathVariable UUID utilisateurId) {
        return service.renvoyer(utilisateurId);
    }
}
