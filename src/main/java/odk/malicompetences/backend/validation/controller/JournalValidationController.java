package odk.malicompetences.backend.validation.controller;

import odk.malicompetences.backend.validation.dto.ValidationLogResponse;
import odk.malicompetences.backend.validation.service.ConsultationJournalService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Journal de validation immuable d'une compétence (cahier des charges v2.0, §4.3). */
@RestController
@PreAuthorize("isAuthenticated()")
public class JournalValidationController {

    private final ConsultationJournalService service;

    public JournalValidationController(ConsultationJournalService service) {
        this.service = service;
    }

    /** Le citoyen propriétaire, un évaluateur habilité ou l'administration nationale. */
    @GetMapping("/api/v1/citoyen-competences/{id}/journal")
    public List<ValidationLogResponse> journal(@PathVariable UUID id) {
        return service.journal(id);
    }
}
