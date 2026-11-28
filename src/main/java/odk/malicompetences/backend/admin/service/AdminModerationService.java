package odk.malicompetences.backend.admin.service;

import odk.malicompetences.backend.admin.dto.ModifierStatutOrganisationRequest;
import odk.malicompetences.backend.admin.dto.ModifierStatutValidationRequest;
import odk.malicompetences.backend.admin.dto.OrganisationAdminResponse;
import odk.malicompetences.backend.admin.dto.ValidationAdminResponse;
import odk.malicompetences.backend.admin.mapper.AdminMapper;
import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.organisation.service.OrganisationService;
import odk.malicompetences.backend.validation.dto.ValidationResponse;
import odk.malicompetences.backend.validation.service.ValidationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Modération par l'administration : statut des organisations et des validations, avec journal d'audit. */
@Service
@Transactional
public class AdminModerationService {

    private final OrganisationService organisations;
    private final ValidationService validations;
    private final AuditLogService audit;
    private final AdminMapper mapper;

    public AdminModerationService(OrganisationService organisations, ValidationService validations,
                                  AuditLogService audit, AdminMapper mapper) {
        this.organisations = organisations;
        this.validations = validations;
        this.audit = audit;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<OrganisationAdminResponse> organisations() {
        return organisations.listerToutes().stream().map(mapper::organisation).toList();
    }

    public OrganisationAdminResponse modifierStatutOrganisation(UUID id, ModifierStatutOrganisationRequest request) {
        if (request.statut() == null) {
            throw new IllegalArgumentException("Le statut est obligatoire.");
        }
        OrganisationAdminResponse r = mapper.organisation(organisations.modifierStatut(id, request.statut(), request.motif()));
        audit.enregistrer("ORGANISATION_STATUT_MODIFIE", "Organisation", id, "SUCCESS");
        return r;
    }

    @Transactional(readOnly = true)
    public List<ValidationAdminResponse> validations() {
        return validations.listerToutes().stream().map(mapper::validation).toList();
    }

    public ValidationResponse modifierStatutValidation(UUID id, ModifierStatutValidationRequest request) {
        if (request.statut() == null) {
            throw new IllegalArgumentException("Le statut est obligatoire.");
        }
        ValidationResponse r = validations.modifierStatut(id, request.statut(), request.commentaire());
        audit.enregistrer("VALIDATION_STATUT_MODIFIE", "Validation", id, "SUCCESS");
        return r;
    }
}
