package odk.malicompetences.backend.common.security;

import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.utilisateur.entity.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

/**
 * Contrôles d'accès communs à tous les modules (point unique : remplace les copies de
 * {@code verifierProprietaire} / {@code estAdministrateur} dispersées dans les services et contrôleurs).
 * <p>
 * L'identité est lue dans le contexte de sécurité : le nom de l'authentification est l'identifiant
 * (UUID) du compte, posé par {@link JwtAuthenticationFilter}.
 */
public final class Acces {

    static final String MESSAGE_REFUS = "Accès refusé : cette ressource ne vous appartient pas.";

    private Acces() {
    }

    /** Administrateur national (ADMIN ou SUPER_ADMIN) pour l'utilisateur connecté. */
    public static boolean estAdministrateur() {
        return estAdministrateur(courante());
    }

    /** Administrateur national (ADMIN ou SUPER_ADMIN) pour cette authentification. */
    public static boolean estAdministrateur(Authentication authentication) {
        return aLeRole(authentication, Role.ADMIN) || aLeRole(authentication, Role.SUPER_ADMIN);
    }

    public static boolean aLeRole(Authentication authentication, Role role) {
        String attendu = "ROLE_" + role.name();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> attendu.equals(a.getAuthority()));
    }

    /** Le compte connecté dispose-t-il de cette permission atomique (cahier des charges v2.0, §3) ? */
    public static boolean aLaPermission(CodePermission permission) {
        return aLaPermission(courante(), permission);
    }

    public static boolean aLaPermission(Authentication authentication, CodePermission permission) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> permission.code().equals(a.getAuthority()));
    }

    /** Identifiant du compte connecté, s'il y en a un et qu'il est valide. */
    public static Optional<UUID> utilisateurId() {
        return utilisateurId(courante());
    }

    public static Optional<UUID> utilisateurId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(authentication.getName()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Vrai si l'authentification correspond exactement à ce compte. */
    public static boolean estLeCompte(Authentication authentication, UUID compteId) {
        return compteId != null && utilisateurId(authentication).map(compteId::equals).orElse(false);
    }

    /**
     * Le compte connecté doit être le propriétaire de la ressource ET disposer de la permission attendue
     * (un administrateur national passe toujours). Sinon : 403.
     */
    public static void exigerProprietaire(UUID proprietaireId, CodePermission permission) {
        Authentication authentication = courante();
        if (estAdministrateur(authentication)) {
            return;
        }
        if (!aLaPermission(authentication, permission) || !estLeCompte(authentication, proprietaireId)) {
            throw new AccessDeniedException(MESSAGE_REFUS);
        }
    }

    private static Authentication courante() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
