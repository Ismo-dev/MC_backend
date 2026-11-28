package odk.malicompetences.backend.admin.service;

import odk.malicompetences.backend.admin.dto.AdminUserResponse;
import odk.malicompetences.backend.admin.dto.ModifierRoleRequest;
import odk.malicompetences.backend.admin.dto.ModifierStatutUtilisateurRequest;
import odk.malicompetences.backend.admin.mapper.AdminMapper;
import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.service.RoleEffectif;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Comptes vus par l'administration : rôle et activation, sans jamais perdre le dernier Super Admin. */
@Service
@Transactional
public class AdminUtilisateurService {

    private final UtilisateurRepository utilisateurs;
    private final RoleEffectif roleEffectif;
    private final AuditLogService audit;
    private final AdminMapper mapper;

    public AdminUtilisateurService(UtilisateurRepository utilisateurs, RoleEffectif roleEffectif,
                                   AuditLogService audit, AdminMapper mapper) {
        this.utilisateurs = utilisateurs;
        this.roleEffectif = roleEffectif;
        this.audit = audit;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> lister() {
        return utilisateurs.findAll().stream().map(u -> mapper.utilisateur(u, roleEffectif.de(u))).toList();
    }

    public AdminUserResponse modifierRole(UUID id, ModifierRoleRequest request) {
        if (request.role() == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }
        if (request.role() == Role.CENTRE_ADMIN) {
            throw new IllegalArgumentException("Le rôle d'administrateur de centre ne s'attribue pas ici : "
                    + "rattachez le compte à un centre (page Centres).");
        }
        Utilisateur user = utilisateur(id);
        boolean retireSuperAdmin = user.getRole() == Role.SUPER_ADMIN && request.role() != Role.SUPER_ADMIN;
        if (retireSuperAdmin && estLeCompteConnecte(user)) {
            throw new IllegalStateException("Un Super Admin ne peut pas retirer lui-même son rôle.");
        }
        if (retireSuperAdmin && user.isActif() && dernierSuperAdminActif()) {
            throw new IllegalStateException("Impossible de rétrograder le dernier Super Admin.");
        }
        Role precedent = user.getRole();
        user.setRole(request.role());
        Utilisateur saved = utilisateurs.save(user);
        audit.enregistrer("UTILISATEUR_ROLE_MODIFIE:" + precedent + "->" + request.role(), "Utilisateur", id, "SUCCESS");
        return mapper.utilisateur(saved, roleEffectif.de(saved));
    }

    public AdminUserResponse modifierStatut(UUID id, ModifierStatutUtilisateurRequest request) {
        Utilisateur user = utilisateur(id);
        if (request.actif() == null) throw new IllegalArgumentException("Le champ actif est obligatoire.");
        boolean desactiveSuperAdmin = user.getRole() == Role.SUPER_ADMIN && !request.actif();
        if (desactiveSuperAdmin && estLeCompteConnecte(user)) {
            throw new IllegalStateException("Vous ne pouvez pas désactiver votre propre compte Super Admin.");
        }
        if (desactiveSuperAdmin && user.isActif() && dernierSuperAdminActif()) {
            throw new IllegalStateException("Impossible de désactiver le dernier Super Admin actif.");
        }
        user.setActif(request.actif());
        Utilisateur saved = utilisateurs.save(user);
        audit.enregistrer("UTILISATEUR_STATUT_MODIFIE:" + saved.isActif(), "Utilisateur", id, "SUCCESS");
        return mapper.utilisateur(saved, saved.getRole());
    }

    private Utilisateur utilisateur(UUID id) {
        return utilisateurs.findById(id).orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));
    }

    private static boolean estLeCompteConnecte(Utilisateur u) {
        return Acces.utilisateurId().map(u.getId()::equals).orElse(false);
    }

    private boolean dernierSuperAdminActif() {
        return utilisateurs.countByRoleAndActifTrue(Role.SUPER_ADMIN) <= 1;
    }
}
