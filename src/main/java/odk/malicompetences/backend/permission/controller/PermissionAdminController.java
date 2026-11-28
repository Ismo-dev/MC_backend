package odk.malicompetences.backend.permission.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.permission.dto.PermissionDtos.AccorderPermissionRequest;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionAccordeeResponse;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionCatalogue;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionsUtilisateurResponse;
import odk.malicompetences.backend.permission.service.PermissionAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Permissions atomiques (cahier des charges v2.0, §3) : catalogue et délégations. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('system:accredit_org')")
public class PermissionAdminController {

    private final PermissionAdminService service;

    public PermissionAdminController(PermissionAdminService service) {
        this.service = service;
    }

    @GetMapping("/permissions")
    public List<PermissionCatalogue> catalogue() {
        return service.catalogue();
    }

    @GetMapping("/utilisateurs/{id}/permissions")
    public PermissionsUtilisateurResponse permissions(@PathVariable UUID id) {
        return service.permissionsDe(id);
    }

    @PostMapping("/utilisateurs/{id}/permissions")
    @ResponseStatus(HttpStatus.CREATED)
    public PermissionAccordeeResponse accorder(@PathVariable UUID id, @Valid @RequestBody AccorderPermissionRequest request) {
        return service.accorder(id, request);
    }

    @DeleteMapping("/permissions-accordees/{delegationId}")
    public PermissionAccordeeResponse revoquer(@PathVariable UUID delegationId) {
        return service.revoquer(delegationId);
    }
}
