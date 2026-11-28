package odk.malicompetences.backend.common.security;

import odk.malicompetences.backend.permission.entity.CodePermission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.UUID;

import static odk.malicompetences.backend.permission.entity.CodePermission.NEED_CREATE_MANAGE;
import static odk.malicompetences.backend.permission.entity.CodePermission.PROFILE_MANAGE_OWN;
import static org.junit.jupiter.api.Assertions.*;

class AccesTest {

    private static final UUID MOI = UUID.randomUUID();

    /** Connecte un compte avec les autorités données (rôles « ROLE_… » ou codes de permission). */
    private static void connecter(UUID id, String... autorites) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                id.toString(), null, Arrays.stream(autorites).map(SimpleGrantedAuthority::new).toList()));
    }

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void leProprietaireAvecLaBonnePermissionEstAutorise() {
        connecter(MOI, "ROLE_CITOYEN", PROFILE_MANAGE_OWN.code());
        assertDoesNotThrow(() -> Acces.exigerProprietaire(MOI, PROFILE_MANAGE_OWN));
    }

    @Test
    void unAutreCompteEstRefuse() {
        connecter(UUID.randomUUID(), PROFILE_MANAGE_OWN.code());
        assertThrows(AccessDeniedException.class, () -> Acces.exigerProprietaire(MOI, PROFILE_MANAGE_OWN));
    }

    @Test
    void leBonCompteSansLaPermissionEstRefuse() {
        connecter(MOI, "ROLE_ORGANISATION", NEED_CREATE_MANAGE.code());
        assertThrows(AccessDeniedException.class, () -> Acces.exigerProprietaire(MOI, PROFILE_MANAGE_OWN));
    }

    @Test
    void unAdministrateurNationalPasseToujours() {
        connecter(UUID.randomUUID(), "ROLE_ADMIN");
        assertDoesNotThrow(() -> Acces.exigerProprietaire(MOI, PROFILE_MANAGE_OWN));
        connecter(UUID.randomUUID(), "ROLE_SUPER_ADMIN");
        assertDoesNotThrow(() -> Acces.exigerProprietaire(MOI, NEED_CREATE_MANAGE));
        assertTrue(Acces.estAdministrateur());
    }

    @Test
    void sansConnexionToutEstRefuse() {
        assertThrows(AccessDeniedException.class, () -> Acces.exigerProprietaire(MOI, PROFILE_MANAGE_OWN));
        assertFalse(Acces.estAdministrateur());
        assertFalse(Acces.aLaPermission(CodePermission.SKILL_EVALUATE));
        assertTrue(Acces.utilisateurId().isEmpty());
    }

    @Test
    void proprietaireInconnuEstRefuse() {
        connecter(MOI, PROFILE_MANAGE_OWN.code());
        assertThrows(AccessDeniedException.class, () -> Acces.exigerProprietaire(null, PROFILE_MANAGE_OWN));
    }

    @Test
    void laPermissionEstLueSousSonCodeOfficiel() {
        connecter(MOI, "need:create_manage");
        assertTrue(Acces.aLaPermission(NEED_CREATE_MANAGE));
        assertFalse(Acces.aLaPermission(PROFILE_MANAGE_OWN));
    }
}
