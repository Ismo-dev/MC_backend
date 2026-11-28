package odk.malicompetences.backend.competence.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Référentiel DOME à 5 niveaux (cahier des charges v2.0, §2.1). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DomeBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur admin, citoyen;

    @BeforeEach
    void preparer() {
        admin = new Utilisateur();
        admin.setTelephone("+22390000081");
        admin.setPasswordHash("x");
        admin.setRole(Role.ADMIN);
        em.persist(admin);
        citoyen = new Utilisateur();
        citoyen.setTelephone("+22370000081");
        citoyen.setPasswordHash("x");
        citoyen.setRole(Role.CITOYEN);
        citoyen.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(citoyen);
        Citoyen c = new Citoyen();
        c.setUtilisateur(citoyen);
        c.setNom("Sidibé");
        c.setPrenom("Awa");
        c.setCodePasseport("MC-2026-DOM081");
        em.persist(c);
        em.flush();
    }

    private String bearer(Utilisateur u) {
        return "Bearer " + jwt.generateToken(u);
    }

    private ResultActions creer(Integer niveau, String parentId, String nom) throws Exception {
        String parent = parentId == null ? "null" : "\"" + parentId + "\"";
        return mvc.perform(post("/api/v1/admin/dome/noeuds").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"niveau\":" + niveau + ",\"parentId\":" + parent + ",\"nom\":\"" + nom + "\"}"));
    }

    private String id(ResultActions r) throws Exception {
        return json.readTree(r.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    private JsonNode lire(String url) throws Exception {
        return json.readTree(mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void lArborescenceAuxCinqNiveauxSeConstruitEtSeConsulteLibrement() throws Exception {
        String n1 = id(creer(1, null, "BTP et Énergies"));
        String n2 = id(creer(2, n1, "Énergies renouvelables"));
        String n3 = id(creer(3, n2, "Technicien solaire"));
        String n4 = id(creer(4, n3, "Installateur photovoltaïque autonome"));
        String n5 = id(creer(5, n4, "Dimensionner un parc de batteries"));

        // Lecture sans connexion : la compétence porte son chemin complet.
        JsonNode feuille = lire("/api/v1/dome/noeuds/" + n5);
        assertEquals(5, feuille.get("niveau").asInt());
        assertTrue(feuille.get("declarable").asBoolean());
        assertEquals(4, feuille.get("chemin").size());
        assertEquals("BTP et Énergies", feuille.get("chemin").get(0).get("nom").asText());
        assertEquals("Installateur photovoltaïque autonome", feuille.get("chemin").get(3).get("nom").asText());
        assertFalse(lire("/api/v1/dome/noeuds/" + n2).get("declarable").asBoolean());
        assertEquals(1, lire("/api/v1/dome/noeuds?parentId=" + n3).size());

        // Autocomplétion : niveaux 4 et 5 par défaut.
        JsonNode trouves = lire("/api/v1/dome/recherche?q=solaire");
        assertEquals(0, trouves.size(), "« Technicien solaire » est de niveau 3 : non déclarable");
        mvc.perform(get("/api/v1/dome/recherche?q=a")).andExpect(status().isBadRequest()); // 2 caractères au moins
        assertEquals(1, lire("/api/v1/dome/recherche?q=photovolta").size());
        assertEquals(1, lire("/api/v1/dome/recherche?q=solaire&niveaux=3").size());

        // Un citoyen peut déclarer une appellation métier (niveau 4) comme une compétence opérationnelle (niveau 5).
        for (String declarable : new String[]{n4, n5}) {
            mvc.perform(post("/api/v1/citoyens/{id}/competences", citoyen.getId()).header("Authorization", bearer(citoyen))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"competenceId\":\"" + declarable + "\",\"niveau\":\"INTERMEDIAIRE\"}"))
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void laStructureEstVerifiee() throws Exception {
        String n1 = id(creer(1, null, "Agriculture"));
        creer(3, n1, "Saut de niveau").andExpect(status().isBadRequest());
        creer(2, null, "Sans parent").andExpect(status().isBadRequest());
        creer(1, n1, "Racine avec parent").andExpect(status().isBadRequest());
        String n2 = id(creer(2, n1, "Irrigation"));
        mvc.perform(delete("/api/v1/admin/dome/noeuds/{id}", n1).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/admin/dome/noeuds/{id}", n2).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        // Un citoyen ne modifie pas le référentiel.
        mvc.perform(post("/api/v1/admin/dome/noeuds").header("Authorization", bearer(citoyen))
                .contentType(MediaType.APPLICATION_JSON).content("{\"niveau\":1,\"nom\":\"Pirate\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void lesAnciensEcransAlimententLeDomeProvisoire() throws Exception {
        String secteur = json.readTree(mvc.perform(post("/api/v1/admin/referentiel/secteurs").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"Numérique\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
        String metier = json.readTree(mvc.perform(post("/api/v1/admin/referentiel/metiers").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"secteurId\":\"" + secteur + "\",\"nom\":\"Développeur web\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();

        JsonNode s = lire("/api/v1/dome/noeuds/" + secteur);
        assertEquals(1, s.get("niveau").asInt(), "un secteur = branche d'activités de niveau 1");
        JsonNode m = lire("/api/v1/dome/noeuds/" + metier);
        assertEquals(4, m.get("niveau").asInt(), "un métier = métier / emploi de niveau 4…");
        assertEquals(3, m.get("chemin").size(), "… sous une sous-famille (3) et une famille (2) créées d'office");
        assertEquals("Numérique", m.get("chemin").get(0).get("nom").asText());

        // La suppression retire aussi les niveaux intermédiaires créés d'office, jamais la branche.
        mvc.perform(delete("/api/v1/admin/referentiel/metiers/{id}", metier).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        assertEquals(0, lire("/api/v1/dome/noeuds?parentId=" + secteur).size());
    }
}
