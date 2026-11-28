package odk.malicompetences.backend.territoire.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;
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
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Découpage territorial et diaspora (cahier des charges v2.0, §2.2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TerritoireDiasporaBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private Territoire bamako, kayes, cercleKayes;
    private Commune communeIV, kayesCentre;
    private Utilisateur admin, fanta, moussa;

    private Territoire territoire(String nom, NiveauTerritoire niveau, Territoire parent) {
        Territoire t = new Territoire();
        t.setNom(nom);
        t.setNiveau(niveau);
        t.setParent(parent);
        em.persist(t);
        return t;
    }

    private Commune commune(String nom, Territoire region, Territoire cercle) {
        Commune c = new Commune();
        c.setNom(nom);
        c.setRegion(region);
        c.setCercle(cercle);
        em.persist(c);
        return c;
    }

    private Utilisateur compte(String tel, Role role, Commune commune) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(tel);
        u.setPasswordHash("non-utilise");
        u.setRole(role);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(u);
        if (role == Role.CITOYEN) {
            Citoyen c = new Citoyen();
            c.setUtilisateur(u);
            c.setNom("Nom");
            c.setPrenom("Prénom");
            c.setCodePasseport("MC-2026-" + tel.substring(tel.length() - 6));
            c.setCommune(commune);
            em.persist(c);
        }
        return u;
    }

    private String bearer(Utilisateur u) {
        return "Bearer " + jwt.generateToken(u);
    }

    @BeforeEach
    void preparer() {
        // Le District de Bamako est au rang d'une région ; ses communes s'y rattachent sans cercle.
        bamako = territoire("Bamako", NiveauTerritoire.DISTRICT, null);
        kayes = territoire("Kayes", NiveauTerritoire.REGION, null);
        cercleKayes = territoire("Cercle de Kayes", NiveauTerritoire.CERCLE, kayes);
        communeIV = commune("Commune IV", bamako, null);
        kayesCentre = commune("Kayes Centre", kayes, cercleKayes);
        admin = compte("+22390000071", Role.ADMIN, null);
        fanta = compte("+22370000071", Role.CITOYEN, communeIV);
        moussa = compte("+22370000072", Role.CITOYEN, communeIV);
        em.flush();
    }

    private JsonNode lire(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private ResultActions ajouterQuartier(Utilisateur par, Commune commune, String nom, String type) throws Exception {
        return mvc.perform(post("/api/v1/communes/{id}/quartiers", commune.getId()).header("Authorization", bearer(par))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"" + nom + "\",\"type\":\"" + type + "\"}"));
    }

    private List<String> quartiersPublics(Commune commune) throws Exception {
        List<String> noms = new ArrayList<>();
        lire(mvc.perform(get("/api/v1/communes/{id}/quartiers", commune.getId())).andExpect(status().isOk()))
                .forEach(q -> noms.add(q.get("nom").asText()));
        return noms;
    }

    private ResultActions monProfil(Utilisateur u, String champs) throws Exception {
        return mvc.perform(put("/api/v1/citoyens/me").header("Authorization", bearer(u)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\":\"Nom\",\"prenom\":\"Prénom\",\"disponibilite\":\"DISPONIBLE\",\"communeId\":\""
                        + communeIV.getId() + "\"" + champs + "}"));
    }

    @Test
    void lesQuartiersProposesNEntrentAuReferentielQuApresValidation() throws Exception {
        ajouterQuartier(admin, communeIV, "Hamdallaye", "QUARTIER").andExpect(status().isCreated());
        JsonNode proposition = lire(ajouterQuartier(fanta, communeIV, "Sabalibougou", "QUARTIER").andExpect(status().isCreated()));
        assertEquals("PROPOSE", proposition.get("statut").asText());
        ajouterQuartier(moussa, communeIV, "sabalibougou", "QUARTIER").andExpect(status().isConflict());

        assertEquals(List.of("Hamdallaye"), quartiersPublics(communeIV));

        // Fanta se rattache à sa propre proposition ; Moussa ne le peut pas tant qu'elle n'est pas validée.
        String id = proposition.get("id").asText();
        assertEquals("Sabalibougou", lire(monProfil(fanta, ",\"quartierVillageId\":\"" + id + "\"").andExpect(status().isOk()))
                .get("quartierVillageNom").asText());
        monProfil(moussa, ",\"quartierVillageId\":\"" + id + "\"").andExpect(status().isBadRequest());

        mvc.perform(patch("/api/v1/admin/quartiers/{id}", id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"VALIDE\"}"))
                .andExpect(status().isOk());
        assertEquals(List.of("Hamdallaye", "Sabalibougou"), quartiersPublics(communeIV));
        monProfil(moussa, ",\"quartierVillageId\":\"" + id + "\"").andExpect(status().isOk());
    }

    @Test
    void unQuartierDUneAutreCommuneEstRefuseEtChangerDeCommuneLeRetire() throws Exception {
        String village = lire(ajouterQuartier(admin, kayesCentre, "Plateau", "QUARTIER")).get("id").asText();
        monProfil(fanta, ",\"quartierVillageId\":\"" + village + "\"").andExpect(status().isBadRequest());

        String hamdallaye = lire(ajouterQuartier(admin, communeIV, "Hamdallaye", "QUARTIER")).get("id").asText();
        monProfil(fanta, ",\"quartierVillageId\":\"" + hamdallaye + "\"").andExpect(status().isOk());
        JsonNode demenage = lire(mvc.perform(put("/api/v1/citoyens/me").header("Authorization", bearer(fanta))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\":\"Nom\",\"prenom\":\"Prénom\",\"disponibilite\":\"DISPONIBLE\",\"communeId\":\"" + kayesCentre.getId() + "\"}"))
                .andExpect(status().isOk()));
        assertTrue(demenage.get("quartierVillageId").isNull(), "le quartier de l'ancienne commune est retiré");
    }

    @Test
    void laDiasporaEnregistrePaysOrigineEtIntervention() throws Exception {
        JsonNode profil = lire(monProfil(fanta, ",\"paysResidence\":\"fr\",\"territoireOrigineId\":\"" + kayes.getId()
                + "\",\"territoireInterventionId\":\"" + bamako.getId() + "\"").andExpect(status().isOk()));
        assertEquals("FR", profil.get("paysResidence").asText());
        assertTrue(profil.get("diaspora").asBoolean());
        assertEquals("Kayes", profil.get("territoireOrigineNom").asText());
        assertEquals("Bamako", profil.get("territoireInterventionNom").asText(), "le District vaut une région");

        monProfil(fanta, ",\"paysResidence\":\"ZZ\"").andExpect(status().isBadRequest());
        monProfil(fanta, ",\"territoireOrigineId\":\"" + cercleKayes.getId() + "\"").andExpect(status().isBadRequest());

        // Champs absents : rien ne change (compatibilité des anciens clients).
        assertTrue(lire(monProfil(fanta, "").andExpect(status().isOk())).get("diaspora").asBoolean());
        // Retour au Mali.
        JsonNode retour = lire(monProfil(fanta, ",\"paysResidence\":\"ML\"").andExpect(status().isOk()));
        assertFalse(retour.get("diaspora").asBoolean());
        assertTrue(retour.get("paysResidence").isNull());
    }
}
