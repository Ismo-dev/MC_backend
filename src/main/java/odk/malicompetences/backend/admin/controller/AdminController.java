package odk.malicompetences.backend.admin.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.admin.dto.*;
import odk.malicompetences.backend.admin.service.*;
import odk.malicompetences.backend.audit.entity.AuditLog;
import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.common.pagination.PageResponse;
import odk.malicompetences.backend.evaluateur.dto.DesignationEvaluateurRequest;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurCentreResponse;
import odk.malicompetences.backend.evaluateur.service.EvaluateurService;
import odk.malicompetences.backend.opportunite.dto.OpportuniteResponse;
import odk.malicompetences.backend.opportunite.service.OpportuniteService;
import odk.malicompetences.backend.validation.dto.ValidationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Espace d'administration nationale : chaque route délègue à son service. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminController {

    private final AdminTableauDeBordService tableauDeBord;
    private final AdminCentreService centres;
    private final AdminModerationService moderation;
    private final AdminUtilisateurService utilisateurs;
    private final AdminTestNumeriqueService tests;
    private final EvaluateurService evaluateurs;
    private final OpportuniteService opportunites;
    private final AuditLogService audit;

    public AdminController(AdminTableauDeBordService tableauDeBord, AdminCentreService centres,
                           AdminModerationService moderation, AdminUtilisateurService utilisateurs,
                           AdminTestNumeriqueService tests, EvaluateurService evaluateurs,
                           OpportuniteService opportunites, AuditLogService audit) {
        this.tableauDeBord = tableauDeBord;
        this.centres = centres;
        this.moderation = moderation;
        this.utilisateurs = utilisateurs;
        this.tests = tests;
        this.evaluateurs = evaluateurs;
        this.opportunites = opportunites;
        this.audit = audit;
    }

    @PatchMapping("/centres/{centreId}/administrateur/{utilisateurId}")
    public AdministrateurCentreResponse definirAdministrateurCentre(@PathVariable UUID centreId, @PathVariable UUID utilisateurId) {
        return centres.definirAdministrateur(centreId, utilisateurId);
    }

    @DeleteMapping("/centres/{centreId}/administrateur")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirerAdministrateurCentre(@PathVariable UUID centreId) {
        centres.retirerAdministrateur(centreId);
    }

    @PostMapping("/evaluateurs")
    @ResponseStatus(HttpStatus.CREATED)
    public EvaluateurCentreResponse designerEvaluateur(@Valid @RequestBody DesignationEvaluateurRequest request) {
        return evaluateurs.designer(request);
    }

    @GetMapping("/centres/{centreId}/evaluateurs")
    public List<EvaluateurCentreResponse> evaluateursDuCentre(@PathVariable UUID centreId) {
        return evaluateurs.listerPourCentre(centreId);
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return tableauDeBord.tableauDeBord();
    }

    @GetMapping("/citoyens")
    public List<CitoyenAdminResponse> citoyens() {
        return tableauDeBord.citoyens();
    }

    @GetMapping("/organisations")
    public List<OrganisationAdminResponse> organisations() {
        return moderation.organisations();
    }

    @PreAuthorize("hasAuthority('system:accredit_org')")
    @PatchMapping("/organisations/{id}/statut")
    public OrganisationAdminResponse modifierStatutOrganisation(@PathVariable UUID id,
                                                                @RequestBody ModifierStatutOrganisationRequest request) {
        return moderation.modifierStatutOrganisation(id, request);
    }

    @GetMapping("/validations")
    public List<ValidationAdminResponse> validations() {
        return moderation.validations();
    }

    @PatchMapping("/validations/{id}/statut")
    public ValidationResponse modifierStatutValidation(@PathVariable UUID id,
                                                       @RequestBody ModifierStatutValidationRequest request) {
        return moderation.modifierStatutValidation(id, request);
    }

    @PreAuthorize("hasAuthority('test:manage_bank')")
    @GetMapping("/tests-numeriques")
    public List<TestAdminResponse> testsNumeriques() {
        return tests.lister();
    }

    @PreAuthorize("hasAuthority('test:manage_bank')")
    @PostMapping("/tests-numeriques")
    @ResponseStatus(HttpStatus.CREATED)
    public TestAdminResponse creerTest(@Valid @RequestBody TestAdminRequest request) {
        return tests.creer(request);
    }

    @PreAuthorize("hasAuthority('test:manage_bank')")
    @PutMapping("/tests-numeriques/{id}")
    public TestAdminResponse modifierTest(@PathVariable UUID id, @Valid @RequestBody TestAdminRequest request) {
        return tests.modifier(id, request);
    }

    @PreAuthorize("hasAuthority('test:manage_bank')")
    @DeleteMapping("/tests-numeriques/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiverTest(@PathVariable UUID id) {
        tests.archiver(id);
    }

    @GetMapping("/opportunites")
    public List<OpportuniteResponse> opportunites() {
        return opportunites.listerToutes();
    }

    @GetMapping("/centres")
    public List<CentreAdminResponse> centres() {
        return centres.lister();
    }

    @GetMapping("/competences")
    public List<CompetenceAdminResponse> competences() {
        return tableauDeBord.competences();
    }

    @GetMapping("/users")
    public List<AdminUserResponse> users() {
        return utilisateurs.lister();
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public AdminUserResponse modifierRole(@PathVariable UUID id, @RequestBody ModifierRoleRequest request) {
        return utilisateurs.modifierRole(id, request);
    }

    @PutMapping("/users/{id}/statut")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public AdminUserResponse modifierStatutUtilisateur(@PathVariable UUID id,
                                                       @Valid @RequestBody ModifierStatutUtilisateurRequest request) {
        return utilisateurs.modifierStatut(id, request);
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PageResponse<AuditLog> auditLogs(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "25") int size) {
        return audit.page(page, size);
    }
}
