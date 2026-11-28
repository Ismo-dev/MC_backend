package odk.malicompetences.backend.talent.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.besoin.entity.StatutBesoin;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.entity.Sexe;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Matching calculé par le serveur et anonymat du talent jusqu'à son accord (cahier des charges v2.0, §4.5). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MatchingMiseEnRelationBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur organisation;
    private Citoyen awa, ibrahim;
    private Besoin besoin;
    private int numero = 300;

    private <T extends DomeNode> T noeud(T n, String nom, DomeNode parent) {
        n.setNom(nom);
        n.setParent(parent);
        em.persist(n);
        return n;
    }

    private Utilisateur compte(Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone("+2237200" + (numero++));
        u.setPasswordHash("x");
        u.setRole(role);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(u);
        return u;
    }

    private Citoyen talent(String prenom, Commune commune, Competence competence, EtatCompetence etat) {
        Citoyen c = new Citoyen();
        c.setUtilisateur(compte(Role.CITOYEN));
        c.setNom("Nom" + prenom);
        c.setPrenom(prenom);
        c.setSexe(Sexe.FEMME);
        c.setPhotoUrl("/api/v1/portfolio-medias/photo.jpg");
        c.setCommune(commune);
        c.setCodePasseport("MC-2026-M" + (numero++));
        em.persist(c);
        CitoyenCompetence cc = new CitoyenCompetence();
        cc.setCitoyen(c);
        cc.setCompetence(competence);
        cc.setNiveau(NiveauCompetence.EXPERT);
        cc.setEtat(etat);
        cc.setDateDeclaration(LocalDateTime.now());
        em.persist(cc);
        return c;
    }

    @BeforeEach
    void preparer() {
        BrancheActivite energie = noeud(new BrancheActivite(), "ÉNERGIE", null);
        Metier electricien = noeud(new Metier(), "Électricien", noeud(new SousFamilleProfessionnelle(), "Installation",
                noeud(new FamilleProfessionnelle(), "Électricité", energie)));
        CompetenceOperationnelle cablage = noeud(new CompetenceOperationnelle(), "Câbler", electricien);

        Territoire segou = new Territoire(); segou.setNom("Ségou"); segou.setNiveau(NiveauTerritoire.REGION); em.persist(segou);
        Territoire kayes = new Territoire(); kayes.setNom("Kayes"); kayes.setNiveau(NiveauTerritoire.REGION); em.persist(kayes);
        Commune segouCentre = new Commune(); segouCentre.setNom("Ségou"); segouCentre.setRegion(segou); em.persist(segouCentre);
        Commune kayesCentre = new Commune(); kayesCentre.setNom("Kayes"); kayesCentre.setRegion(kayes); em.persist(kayesCentre);

        awa = talent("Awa", segouCentre, cablage, EtatCompetence.VALIDEE);
        ibrahim = talent("Ibrahim", kayesCentre, cablage, EtatCompetence.TESTEE);

        organisation = compte(Role.ORGANISATION);
        Organisation org = new Organisation();
        org.setUtilisateur(organisation);
        org.setNom("Solaire Mali SA");
        org.setStatut(StatutOrganisation.APPROUVEE);
        em.persist(org);

        besoin = new Besoin();
        besoin.setOrganisation(org);
        besoin.setTitre("Électriciens pour mini-réseau");
        besoin.setStatut(StatutBesoin.OUVERT);
        besoin.setCommune(segouCentre);
        besoin.setDateCreation(LocalDateTime.now());
        em.persist(besoin);
        BesoinCompetence exigence = new BesoinCompetence();
        exigence.setBesoin(besoin);
        exigence.setCompetence(cablage);
        exigence.setNiveauMinimum(NiveauCompetence.INTERMEDIAIRE);
        exigence.setQuantite(2);
        em.persist(exigence);
        em.flush();
    }

    private JsonNode appeler(MockHttpServletRequestBuilder requete, Utilisateur qui, String corps, int attendu) throws Exception {
        requete.header("Authorization", "Bearer " + jwt.generateToken(qui));
        if (corps != null) requete.contentType(MediaType.APPLICATION_JSON).content(corps);
        String reponse = mvc.perform(requete).andExpect(status().is(attendu)).andReturn().getResponse().getContentAsString();
        return reponse.isEmpty() ? null : json.readTree(reponse);
    }

    @Test
    void leScoreEstCalculeParLeServeurEtLeTalentResteAnonymeJusquaSonAccord() throws Exception {
        // Matching : 40/30/20/10. Awa = 40 + 30 (VALIDEE) + 20 (même commune) + 0 ; Ibrahim = 40 + 21 (TESTEE) + 0 + 0.
        JsonNode classement = appeler(get("/api/v1/matching/besoins/{id}", besoin.getId()), organisation, null, 200);
        assertEquals(2, classement.size());
        assertEquals(awa.getId().toString(), classement.get(0).get("talentId").asText());
        assertEquals(90, classement.get(0).get("score").asInt());
        assertEquals(100, classement.get(0).get("scoreProximite").asInt());
        assertEquals(61, classement.get(1).get("score").asInt());
        assertEquals(70, classement.get(1).get("scoreVerification").asInt());
        assertFalse(classement.toString().contains("NomAwa"), "classement anonyme");

        // Suivi : le score envoyé par le client est ignoré ; le nom reste masqué.
        String demandeSuivi = "{\"organisationId\":\"" + organisation.getId() + "\",\"besoinId\":\"" + besoin.getId()
                + "\",\"citoyenId\":\"" + awa.getId() + "\",\"statut\":\"A_L_ETUDE\",\"scoreCorrespondance\":3,"
                + "\"detailsCorrespondance\":\"{}\"}";
        JsonNode suivi = appeler(post("/api/v1/suivi-talents"), organisation, demandeSuivi, 201);
        assertEquals(90, suivi.get("scoreCorrespondance").asInt());
        assertTrue(suivi.get("detailsCorrespondance").asText().contains("\"total\":90"));
        String pseudo = "Profil-" + awa.getId().toString().substring(0, 8);
        assertEquals(pseudo, suivi.get("citoyenNomComplet").asText());
        String suiviId = suivi.get("id").asText();
        assertEquals(90, appeler(put("/api/v1/suivi-talents/{id}", suiviId), organisation,
                demandeSuivi.replace("A_L_ETUDE", "CONTACT_EN_COURS").replace(":3,", ":99,"), 200)
                .get("scoreCorrespondance").asInt(), "recalculé à la modification aussi");

        // Demande de mise en relation : ni nom ni coordonnées avant l'accord du talent.
        JsonNode demande = appeler(post("/api/v1/demandes-mise-en-relation"), organisation,
                "{\"demandeurId\":\"" + organisation.getId() + "\",\"destinataireId\":\"" + awa.getId()
                        + "\",\"suiviBesoinTalentId\":\"" + suiviId + "\",\"statut\":\"EN_ATTENTE\",\"message\":\"Mission à Ségou\"}", 201);
        assertEquals(pseudo, demande.get("destinataireNomComplet").asText());
        assertTrue(demande.get("destinataireTelephone").isNull());
        assertEquals("Solaire Mali SA", demande.get("demandeurNomComplet").asText());
        String demandeId = demande.get("id").asText();

        // Le talent voit sa demande, avec le nom de l'organisation.
        JsonNode recue = appeler(get("/api/v1/demandes-mise-en-relation/mes-demandes"), awa.getUtilisateur(), null, 200);
        assertEquals("Solaire Mali SA", recue.get(0).get("demandeurNomComplet").asText());

        // Après acceptation : nom et coordonnées révélés à l'organisation, dans la demande comme dans le suivi.
        appeler(patch("/api/v1/demandes-mise-en-relation/{id}/reponse", demandeId), awa.getUtilisateur(),
                "{\"statut\":\"ACCEPTEE\"}", 200);
        JsonNode acceptee = appeler(get("/api/v1/demandes-mise-en-relation/{id}", demandeId), organisation, null, 200);
        assertEquals("Awa NomAwa", acceptee.get("destinataireNomComplet").asText());
        assertEquals(awa.getUtilisateur().getTelephone(), acceptee.get("destinataireTelephone").asText());
        assertEquals("Awa NomAwa", appeler(get("/api/v1/suivi-talents/{id}", suiviId), organisation, null, 200)
                .get("citoyenNomComplet").asText());
    }
}
