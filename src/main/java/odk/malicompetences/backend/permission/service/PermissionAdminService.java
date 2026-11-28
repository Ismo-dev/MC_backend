package odk.malicompetences.backend.permission.service;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.permission.dto.PermissionDtos.AccorderPermissionRequest;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionAccordeeResponse;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionCatalogue;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionsUtilisateurResponse;
import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.permission.mapper.PermissionMapper;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Administration des permissions atomiques (cahier des charges v2.0, §3) : catalogue, droits en vigueur, délégations. */
@Service
@Transactional
public class PermissionAdminService {

    private final PermissionService permissions;
    private final UtilisateurRepository utilisateurs;
    private final PermissionMapper mapper;

    public PermissionAdminService(PermissionService permissions, UtilisateurRepository utilisateurs, PermissionMapper mapper) {
        this.permissions = permissions;
        this.utilisateurs = utilisateurs;
        this.mapper = mapper;
    }

    /** Les 10 permissions du cahier des charges et celles qui peuvent être déléguées. */
    public List<PermissionCatalogue> catalogue() {
        return Arrays.stream(CodePermission.values()).map(mapper::catalogue).toList();
    }

    @Transactional(readOnly = true)
    public PermissionsUtilisateurResponse permissionsDe(UUID utilisateurId) {
        Utilisateur utilisateur = utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        List<String> effectives = permissions.effectives(utilisateur).stream().map(CodePermission::code).sorted().toList();
        List<PermissionAccordeeResponse> delegations = permissions.historique(utilisateurId).stream()
                .map(mapper::accordee).toList();
        return new PermissionsUtilisateurResponse(utilisateurId, effectives, delegations);
    }

    public PermissionAccordeeResponse accorder(UUID utilisateurId, AccorderPermissionRequest request) {
        CodePermission permission = CodePermission.depuisCode(request.permission().trim())
                .orElseThrow(() -> new IllegalArgumentException("Permission inconnue : " + request.permission()));
        return mapper.accordee(permissions.accorder(utilisateurId, permission, request.organisationId(),
                request.centreId(), request.motif(), auteur(), estSuperAdmin()));
    }

    public PermissionAccordeeResponse revoquer(UUID delegationId) {
        return mapper.accordee(permissions.revoquer(delegationId, auteur(), estSuperAdmin()));
    }

    private static UUID auteur() {
        return Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identité de session invalide."));
    }

    private static boolean estSuperAdmin() {
        return Acces.aLeRole(SecurityContextHolder.getContext().getAuthentication(), Role.SUPER_ADMIN);
    }
}
