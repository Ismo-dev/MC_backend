package odk.malicompetences.backend.auth.controller;

import odk.malicompetences.backend.utilisateur.entity.Role;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Le changement de mot de passe était réservé au rôle CITOYEN : organisations, administrateurs de centre,
 * admins… ne pouvaient pas changer le leur. Tout compte connecté doit franchir la sécurité HTTP.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChangementMotDePasseSecuriteTest {

    @Autowired
    private MockMvc mvc;

    private static String corps(UUID id) {
        return """
                {"utilisateurId":"%s","ancienMotDePasse":"ancien-mdp-123","nouveauMotDePasse":"nouveau-mdp-123"}
                """.formatted(id);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void toutCompteConnecteFranchitLaSecurite(Role role) throws Exception {
        UUID id = UUID.randomUUID();
        // Le compte n'existe pas en base : le service répond 400 « Utilisateur introuvable ».
        // L'essentiel est qu'il ne s'agisse plus d'un 403 dû au rôle.
        mvc.perform(put("/api/v1/auth/mot-de-passe")
                        .with(user(id.toString()).roles(role.name()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps(id)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sansConnexionLaRequeteEstRefusee() throws Exception {
        mvc.perform(put("/api/v1/auth/mot-de-passe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }
}
