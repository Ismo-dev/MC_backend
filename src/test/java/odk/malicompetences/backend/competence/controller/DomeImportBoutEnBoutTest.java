package odk.malicompetences.backend.competence.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.repository.DomeNodeRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Import du DOME officiel de l'ANPE et fiches emploi / métier (décision D1). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DomeImportBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    @Autowired private DomeNodeRepository noeuds;
    private final ObjectMapper json = new ObjectMapper();
    private Utilisateur admin, citoyen;

    private static final String FICHIER = """
            Code DOME;Intitulé;Définition;Savoir;Différentes appellations;Statut publié;Parcours
            12020105;LOGISTICIEN;Organise et optimise les flux.;Gestion des stocks, transport;Agent logistique;oui;
            12;TRANSPORTS;;;;;
            120201;TRANSPORTS ROUTIERS DE PASSAGERS;;;;;
            1202;TRANSPORTS ROUTIERS;;;;;
            12020105-01;Planifier une tournée de livraison;;;;;FORMEL
            12020106;CHAUFFEUR DE BUS;Conduit un bus.;;;non;
            123;Code tronqué;;;;;
            99999999;Orphelin;;;;;
            1202;Doublon;;;;;
            """;

    @BeforeEach
    void preparer() {
        admin = compte("+22390000091", Role.ADMIN);
        citoyen = compte("+22370000091", Role.CITOYEN);
        em.flush();
    }

    private Utilisateur compte(String tel, Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(tel);
        u.setPasswordHash("x");
        u.setRole(role);
        em.persist(u);
        return u;
    }

    private JsonNode importer(String contenu, boolean simulation, Utilisateur qui, int attendu) throws Exception {
        String reponse = mvc.perform(multipart("/api/v1/admin/dome/import")
                        .file(new MockMultipartFile("fichier", "dome.csv", "text/csv", contenu.getBytes(StandardCharsets.UTF_8)))
                        .param("simulation", String.valueOf(simulation))
                        .header("Authorization", "Bearer " + jwt.generateToken(qui)))
                .andExpect(status().is(attendu)).andReturn().getResponse().getContentAsString();
        return reponse.isEmpty() ? null : json.readTree(reponse);
    }

    @Test
    void importComplet() throws Exception {
        importer(FICHIER, false, citoyen, 403);

        JsonNode simulation = importer(FICHIER, true, admin, 200);
        assertEquals(9, simulation.get("lignes").asInt());
        assertEquals(6, simulation.get("crees").asInt());
        assertEquals(3, simulation.get("erreurs").size());
        assertTrue(noeuds.findByCode("12").isEmpty(), "la simulation n'enregistre rien");

        JsonNode rapport = importer(FICHIER, false, admin, 200);
        assertEquals(6, rapport.get("crees").asInt());
        assertEquals(2, rapport.get("fiches").asInt());
        JsonNode erreurs = rapport.get("erreurs");
        assertEquals("123", erreurs.get(0).get("code").asText());
        assertTrue(erreurs.get(1).get("message").asText().contains("Parent « 999999 »"));
        assertTrue(erreurs.get(2).get("message").asText().contains("double"));
        em.flush();
        em.clear();

        // Hiérarchie retrouvée par le préfixe du code ; la compétence (niveau 5) hérite de son métier.
        Metier logisticien = (Metier) noeuds.findByCode("12020105").orElseThrow();
        assertEquals("120201", logisticien.getSousFamille().getCode());
        assertEquals("12", logisticien.getBrancheActivite().getCode());
        Competence tournee = (Competence) noeuds.findByCode("12020105-01").orElseThrow();
        assertEquals("LOGISTICIEN", tournee.getMetier().getNom());

        // Fiche publiée : lisible sans compte, avec son rattachement.
        JsonNode fiche = json.readTree(mvc.perform(get("/api/v1/dome/fiches/12020105"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals("LOGISTICIEN", fiche.get("intitule").asText());
        assertEquals("Gestion des stocks, transport", fiche.get("savoir").asText());
        assertEquals("Agent logistique", fiche.get("differentesAppellations").asText());
        assertEquals(3, fiche.get("rattachement").size());
        assertEquals("TRANSPORTS", fiche.get("rattachement").get(0).get("nom").asText());

        // Fiche non publiée : invisible du public, visible de l'administration.
        mvc.perform(get("/api/v1/dome/fiches/12020106")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/dome/fiches/12020106").header("Authorization", "Bearer " + jwt.generateToken(admin)))
                .andExpect(status().isOk());

        // Nouvelle version du fichier : mise à jour par code, sans doublon.
        JsonNode maj = importer(FICHIER.replace("LOGISTICIEN;", "LOGISTICIEN (révisé);"), false, admin, 200);
        assertEquals(0, maj.get("crees").asInt());
        assertEquals(6, maj.get("misAJour").asInt());
        em.flush();
        em.clear();
        assertEquals("LOGISTICIEN (révisé)", noeuds.findByCode("12020105").orElseThrow().getNom());
    }

    @Test
    void leCodeDOMERespecteLaHierarchie() throws Exception {
        importer("code;intitule\n12;TRANSPORTS\n", false, admin, 200);
        em.flush();
        String branche = noeuds.findByCode("12").orElseThrow().getId().toString();
        String bearer = "Bearer " + jwt.generateToken(admin);
        // 4 chiffres attendus pour une famille, et commençant par le code de la branche.
        for (String code : new String[]{"120", "1302"}) {
            mvc.perform(post("/api/v1/admin/dome/noeuds").header("Authorization", bearer)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"niveau\":2,\"parentId\":\"" + branche + "\",\"nom\":\"Famille " + code
                                    + "\",\"code\":\"" + code + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/admin/dome/noeuds").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"niveau\":2,\"parentId\":\"" + branche + "\",\"nom\":\"TRANSPORTS ROUTIERS\",\"code\":\"1202\"}"))
                .andExpect(status().isCreated());
    }
}
