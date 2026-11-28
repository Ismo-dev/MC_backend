package odk.malicompetences.backend.permission.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.entity.StatutCentre;
import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.evaluateur.repository.EvaluateurCentreRepository;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.permission.entity.PermissionAccordee;
import odk.malicompetences.backend.permission.repository.PermissionAccordeeRepository;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.service.RoleEffectif;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Permissions effectives d'un compte (cahier des charges v2.0, §3) = permissions du compte socle selon le profil
 * ∪ permissions découlant des données (évaluateur désigné dans un centre) ∪ permissions déléguées en vigueur.
 */
@Service
@Transactional
public class PermissionService {

    private final PermissionAccordeeRepository accordees;
    private final UtilisateurRepository utilisateurs;
    private final OrganisationRepository organisations;
    private final CentreRepository centres;
    private final EvaluateurCentreRepository evaluateurs;
    private final RoleEffectif roleEffectif;
    private final AuditLogService audit;

    public PermissionService(PermissionAccordeeRepository accordees, UtilisateurRepository utilisateurs,
                             OrganisationRepository organisations, CentreRepository centres,
                             EvaluateurCentreRepository evaluateurs, RoleEffectif roleEffectif,
                             AuditLogService audit) {
        this.accordees = accordees;
        this.utilisateurs = utilisateurs;
        this.organisations = organisations;
        this.centres = centres;
        this.evaluateurs = evaluateurs;
        this.roleEffectif = roleEffectif;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Set<CodePermission> effectives(Utilisateur utilisateur) {
        Set<CodePermission> permissions = EnumSet.noneOf(CodePermission.class);
        if (utilisateur == null || !utilisateur.isActif()) {
            return permissions;
        }
        permissions.addAll(PermissionsParDefaut.pour(roleEffectif.de(utilisateur)));
        // skill:evaluate découle de la désignation dans un centre (restreinte à des compétences et méthodes).
        if (!evaluateurs.findByCitoyenIdAndActifTrue(utilisateur.getId()).isEmpty()) {
            permissions.add(CodePermission.SKILL_EVALUATE);
        }
        for (PermissionAccordee accordee : accordees.findByUtilisateurIdAndRevoqueeLeIsNull(utilisateur.getId())) {
            if (rattachementValide(accordee)) {
                permissions.add(accordee.getPermission());
            }
        }
        return permissions;
    }

    @Transactional(readOnly = true)
    public List<PermissionAccordee> historique(UUID utilisateurId) {
        exigerUtilisateur(utilisateurId);
        return accordees.findByUtilisateurIdOrderByAccordeeLeDesc(utilisateurId);
    }

    /**
     * Délègue une permission. Seules les permissions « délégables » s'accordent ; system:accredit_org ne peut
     * être déléguée que par un SuperAdmin ; cohort:bulk_import exige une organisation accréditée.
     */
    public PermissionAccordee accorder(UUID utilisateurId, CodePermission permission, UUID organisationId,
                                       UUID centreId, String motif, UUID accordeePar, boolean parSuperAdmin) {
        if (!permission.delegable()) {
            throw new IllegalArgumentException("La permission " + permission.code()
                    + " découle du profil du compte et ne peut pas être accordée manuellement.");
        }
        if (permission == CodePermission.SYSTEM_ACCREDIT_ORG && !parSuperAdmin) {
            throw new AccessDeniedException("Seul un SuperAdmin peut déléguer la permission system:accredit_org.");
        }
        if (organisationId != null && centreId != null) {
            throw new IllegalArgumentException("Une permission se rattache à une organisation OU à un centre, pas aux deux.");
        }
        Utilisateur utilisateur = exigerUtilisateur(utilisateurId);
        if (!utilisateur.isActif()) {
            throw new IllegalStateException("Ce compte est désactivé.");
        }
        if (permission == CodePermission.COHORT_BULK_IMPORT && organisationId == null) {
            throw new IllegalArgumentException("cohort:bulk_import doit être rattachée à l'organisation accréditée qui importe.");
        }
        if (organisationId != null) {
            Organisation organisation = organisations.findById(organisationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Organisation introuvable."));
            if (organisation.getStatut() != StatutOrganisation.APPROUVEE) {
                throw new IllegalStateException("L'organisation doit être accréditée (approuvée) avant toute délégation.");
            }
            if (!organisation.getId().equals(utilisateurId)) {
                throw new IllegalArgumentException("Une permission d'organisation est accordée au compte de cette organisation.");
            }
        }
        if (centreId != null) {
            Centre centre = centres.findById(centreId)
                    .orElseThrow(() -> new ResourceNotFoundException("Centre introuvable."));
            if (centre.getStatut() != StatutCentre.ACTIF) {
                throw new IllegalStateException("Le centre doit être actif avant toute délégation.");
            }
        }
        if (accordees.existsByUtilisateurIdAndPermissionAndRevoqueeLeIsNull(utilisateurId, permission)) {
            throw new IllegalStateException("Ce compte dispose déjà de la permission " + permission.code() + ".");
        }

        PermissionAccordee accordee = new PermissionAccordee();
        accordee.setUtilisateurId(utilisateurId);
        accordee.setPermission(permission);
        accordee.setOrganisationId(organisationId);
        accordee.setCentreId(centreId);
        accordee.setMotif(motif == null || motif.isBlank() ? null : motif.trim());
        accordee.setAccordeeParId(accordeePar);
        accordee.setAccordeeLe(LocalDateTime.now());
        PermissionAccordee enregistree = accordees.save(accordee);
        audit.enregistrer("PERMISSION_ACCORDEE:" + permission.code(), "Utilisateur", utilisateurId, "SUCCESS");
        return enregistree;
    }

    /** Révoque une délégation (l'historique est conservé). */
    public PermissionAccordee revoquer(UUID accordeeId, UUID revoqueePar, boolean parSuperAdmin) {
        PermissionAccordee accordee = accordees.findById(accordeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Délégation introuvable."));
        if (!accordee.estActive()) {
            throw new IllegalStateException("Cette délégation est déjà révoquée.");
        }
        if (accordee.getPermission() == CodePermission.SYSTEM_ACCREDIT_ORG && !parSuperAdmin) {
            throw new AccessDeniedException("Seul un SuperAdmin peut révoquer la permission system:accredit_org.");
        }
        accordee.setRevoqueeLe(LocalDateTime.now());
        accordee.setRevoqueeParId(revoqueePar);
        PermissionAccordee enregistree = accordees.save(accordee);
        audit.enregistrer("PERMISSION_REVOQUEE:" + accordee.getPermission().code(), "Utilisateur",
                accordee.getUtilisateurId(), "SUCCESS");
        return enregistree;
    }

    /** Une délégation rattachée à une organisation suspendue ou à un centre inactif ne donne plus de droit. */
    private boolean rattachementValide(PermissionAccordee accordee) {
        if (accordee.getOrganisationId() != null) {
            return organisations.findById(accordee.getOrganisationId())
                    .map(o -> o.getStatut() == StatutOrganisation.APPROUVEE).orElse(false);
        }
        if (accordee.getCentreId() != null) {
            return centres.findById(accordee.getCentreId())
                    .map(c -> c.getStatut() == StatutCentre.ACTIF).orElse(false);
        }
        return true;
    }

    private Utilisateur exigerUtilisateur(UUID id) {
        return utilisateurs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
    }
}
