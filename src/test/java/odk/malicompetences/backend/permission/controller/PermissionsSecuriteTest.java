package odk.malicompetences.backend.permission.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bout en bout : vrais comptes en base, vrai JWT, autorités chargées par CustomUserDetailsService.
 * Vérifie que les endpoints sont gardés par les permissions atomiques et qu'une délégation s'applique
 * dès la requête suivante (sans reconnexion).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PermissionsSecuriteTest {

    private static final AtomicInteger NUMERO = new AtomicInteger(70_100_000);

    @Autowired private MockMvc mvc;
    @Autowired private UtilisateurRepository utilisateurs;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur compte(Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone("+223" + NUMERO.incrementAndGet());
        u.setPasswordHash("non-utilise");
        u.setRole(role);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        return utilisateurs.saveAndFlush(u);
    }

    private String bearer(Utilisateur u) {
        return "Bearer " + jwt.generateToken(u);
    }

    private List<String> permissionsDe(Utilisateur u) throws Exception {
        String corps = mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(u)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> codes = new ArrayList<>();
        json.readTree(corps).get("permissions").forEach(n -> codes.add(n.asText()));
        return codes;
    }

    @Test
    void meRenvoieLesPermissionsEnVigueurSousLeurCodeOfficiel() throws Exception {
        assertEquals(List.of("profile:manage_own", "talent:search_proximity"), permissionsDe(compte(Role.CITOYEN)));
        assertEquals(List.of("analytics:view_macro"), permissionsDe(compte(Role.INSTITUTION)));
        assertEquals(List.of("agent:assisted_signup"), permissionsDe(compte(Role.AGENT_TERRAIN)));
    }

    @Test
    void lAdministrationDesPermissionsExigeSystemAccreditOrg() throws Exception {
        mvc.perform(get("/api/v1/admin/permissions").header("Authorization", bearer(compte(Role.CITOYEN))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/permissions").header("Authorization", bearer(compte(Role.ADMIN))))
                .andExpect(status().isOk());
    }

    @Test
    void uneDelegationOuvreLAccesDesLaRequeteSuivantePuisSaRevocationLeReferme() throws Exception {
        Utilisateur superAdmin = compte(Role.SUPER_ADMIN);
        Utilisateur organisation = compte(Role.ORGANISATION);
        String jetonOrganisation = bearer(organisation);

        // Sans délégation : la gestion des opportunités est refusée.
        mvc.perform(get("/api/v1/opportunites/gestion").header("Authorization", jetonOrganisation))
                .andExpect(status().isForbidden());

        // Le SuperAdmin délègue opportunity:publish.
        String corps = mvc.perform(post("/api/v1/admin/utilisateurs/{id}/permissions", organisation.getId())
                        .header("Authorization", bearer(superAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permission\":\"opportunity:publish\",\"motif\":\"Partenaire pilote\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode delegation = json.readTree(corps);
        assertEquals("opportunity:publish", delegation.get("permission").asText());
        assertEquals(superAdmin.getId().toString(), delegation.get("accordeeParId").asText());

        // Même jeton, requête suivante : l'accès est ouvert.
        mvc.perform(get("/api/v1/opportunites/gestion").header("Authorization", jetonOrganisation))
                .andExpect(status().isOk());

        // Révocation : l'accès est refermé, l'historique reste consultable.
        mvc.perform(delete("/api/v1/admin/permissions-accordees/{id}", delegation.get("id").asText())
                        .header("Authorization", bearer(superAdmin)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/opportunites/gestion").header("Authorization", jetonOrganisation))
                .andExpect(status().isForbidden());
        String historique = mvc.perform(get("/api/v1/admin/utilisateurs/{id}/permissions", organisation.getId())
                        .header("Authorization", bearer(superAdmin)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode h = json.readTree(historique);
        assertEquals(1, h.get("delegations").size());
        assertFalse(h.get("delegations").get(0).get("active").asBoolean());
    }

    @Test
    void unAdminNePeutPasDeleguerSystemAccreditOrg() throws Exception {
        mvc.perform(post("/api/v1/admin/utilisateurs/{id}/permissions", compte(Role.CITOYEN).getId())
                        .header("Authorization", bearer(compte(Role.ADMIN)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permission\":\"system:accredit_org\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unePermissionInconnueEstRefusee() throws Exception {
        mvc.perform(post("/api/v1/admin/utilisateurs/{id}/permissions", compte(Role.CITOYEN).getId())
                        .header("Authorization", bearer(compte(Role.SUPER_ADMIN)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permission\":\"tout:faire\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lesEndpointsSontGardesParLesPermissionsDuDocument() throws Exception {
        Utilisateur citoyen = compte(Role.CITOYEN);
        Utilisateur organisation = compte(Role.ORGANISATION);
        Utilisateur agent = compte(Role.AGENT_TERRAIN);

        // need:create_manage
        mvc.perform(get("/api/v1/besoins").header("Authorization", bearer(citoyen))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/besoins").header("Authorization", bearer(organisation))).andExpect(status().isOk());
        // skill:evaluate
        mvc.perform(get("/api/v1/evaluateur/demandes").header("Authorization", bearer(citoyen))).andExpect(status().isForbidden());
        // test:manage_bank
        mvc.perform(get("/api/v1/admin/tests-numeriques").header("Authorization", bearer(organisation))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/tests-numeriques").header("Authorization", bearer(compte(Role.ADMIN)))).andExpect(status().isOk());
        // agent:assisted_signup : un citoyen ne peut pas enrôler (corps valide : la validation passe avant les droits),
        // l'agent franchit la sécurité (400 : corps vide)
        mvc.perform(post("/api/v1/agent/inscriptions").header("Authorization", bearer(citoyen))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"telephone\":\"70999999\",\"nom\":\"Traoré\",\"prenom\":\"Ali\",\"consentementRecueilli\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/agent/inscriptions").header("Authorization", bearer(agent))
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        // profile:manage_own : une organisation n'a pas de passeport compétences
        mvc.perform(get("/api/v1/citoyens/me").header("Authorization", bearer(organisation))).andExpect(status().isForbidden());
        // system:accredit_org
        mvc.perform(patch("/api/v1/admin/organisations/{id}/statut", UUID.randomUUID())
                .header("Authorization", bearer(organisation))
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
    }
}
