package odk.malicompetences.backend.talent.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.entity.Sexe;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.territoire.entity.*;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recherche recruteur multicritère et recherche de proximité (cahier des charges v2.0, §4.4, décision D4). */
@SpringBootTest(properties = "app.proximite.contacts-par-jour=2")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RechercheProximiteBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private FamilleProfessionnelle energies, btp;
    private CompetenceOperationnelle cablage, maconnerie;
    private Territoire segou, cercleSegou, kayes;
    private Commune segouCentre, kayesCentre;
    private QuartierVillage q1, q2;
    private Utilisateur organisation, client, agent;
    private final Map<String, UUID> ids = new HashMap<>();
    private int numero = 100;

    private <T extends DomeNode> T noeud(T n, String nom, DomeNode parent) {
        n.setNom(nom);
        n.setParent(parent);
        em.persist(n);
        return n;
    }

    private Territoire territoire(String nom, NiveauTerritoire niveau, Territoire parent) {
        Territoire t = new Territoire();
        t.setNom(nom);
        t.setNiveau(niveau);
        t.setParent(parent);
        em.persist(t);
        return t;
    }

    private Utilisateur compte(Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone("+2237100" + (numero++));
        u.setPasswordHash("x");
        u.setRole(role);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(u);
        return u;
    }

    /** Un talent au profil complet (visible), avec une compétence dans l'état donné. */
    private Citoyen talent(String prenom, Commune commune, QuartierVillage quartier, CompetenceOperationnelle competence,
                           EtatCompetence etat, boolean prestationsLocales) {
        Utilisateur u = compte(Role.CITOYEN);
        Citoyen c = new Citoyen();
        c.setUtilisateur(u);
        c.setNom("Nom" + prenom);
        c.setPrenom(prenom);
        c.setSexe(Sexe.FEMME);
        c.setPhotoUrl("/api/v1/portfolio-medias/photo.jpg");
        c.setCommune(commune);
        c.setQuartierVillage(quartier);
        c.setPrestationsLocales(prestationsLocales);
        c.setCodePasseport("MC-2026-T" + (numero++));
        em.persist(c);
        CitoyenCompetence cc = new CitoyenCompetence();
        cc.setCitoyen(c);
        cc.setCompetence(competence);
        cc.setNiveau(NiveauCompetence.EXPERT);
        cc.setEtat(etat);
        cc.setDateDeclaration(LocalDateTime.now());
        em.persist(cc);
        ids.put(prenom, c.getId());
        return c;
    }

    @BeforeEach
    void preparer() {
        BrancheActivite d1 = noeud(new BrancheActivite(), "BTP et Énergies", null);
        energies = noeud(new FamilleProfessionnelle(), "Énergies renouvelables", d1);
        Metier installateur = noeud(new Metier(), "Installateur solaire",
                noeud(new SousFamilleProfessionnelle(), "Technicien solaire", energies));
        cablage = noeud(new CompetenceOperationnelle(), "Câbler un panneau", installateur);
        btp = noeud(new FamilleProfessionnelle(), "Bâtiment", d1);
        maconnerie = noeud(new CompetenceOperationnelle(), "Monter un mur",
                noeud(new Metier(), "Maçon", noeud(new SousFamilleProfessionnelle(), "Gros œuvre", btp)));

        segou = territoire("Ségou", NiveauTerritoire.REGION, null);
        cercleSegou = territoire("Cercle de Ségou", NiveauTerritoire.CERCLE, segou);
        kayes = territoire("Kayes", NiveauTerritoire.REGION, null);
        segouCentre = new Commune(); segouCentre.setNom("Ségou centre"); segouCentre.setRegion(segou); segouCentre.setCercle(cercleSegou); em.persist(segouCentre);
        kayesCentre = new Commune(); kayesCentre.setNom("Kayes centre"); kayesCentre.setRegion(kayes); em.persist(kayesCentre);
        q1 = new QuartierVillage(); q1.setCommune(segouCentre); q1.setNom("Pelengana"); q1.setType(TypeLocalite.QUARTIER);
        q1.setStatut(StatutLocalite.VALIDE); q1.setCreeLe(LocalDateTime.now()); em.persist(q1);
        q2 = new QuartierVillage(); q2.setCommune(segouCentre); q2.setNom("Médine"); q2.setType(TypeLocalite.QUARTIER);
        q2.setStatut(StatutLocalite.VALIDE); q2.setCreeLe(LocalDateTime.now()); em.persist(q2);

        talent("Awa", segouCentre, q1, cablage, EtatCompetence.VALIDEE, true);
        talent("Ibrahim", segouCentre, q2, cablage, EtatCompetence.TESTEE, true);
        talent("Kadia", segouCentre, null, cablage, EtatCompetence.EN_COURS, true);
        talent("Oumar", segouCentre, null, cablage, EtatCompetence.VALIDEE, false);
        talent("Seydou", kayesCentre, null, maconnerie, EtatCompetence.VALIDEE, true);
        Citoyen fatou = talent("Fatou", null, null, cablage, EtatCompetence.VALIDEE, false);
        fatou.setPaysResidence("FR");
        fatou.setTerritoireIntervention(segou);
        talent("Inactif", segouCentre, q1, cablage, EtatCompetence.VALIDEE, true).getUtilisateur().setActif(false);

        organisation = compte(Role.ORGANISATION);
        Organisation org = new Organisation();
        org.setUtilisateur(organisation);
        org.setNom("Solaire Mali SA");
        org.setStatut(StatutOrganisation.APPROUVEE);
        em.persist(org);
        client = compte(Role.CITOYEN);
        Citoyen profilClient = new Citoyen();
        profilClient.setUtilisateur(client);
        profilClient.setNom("Client");
        profilClient.setPrenom("Moussa");
        profilClient.setCodePasseport("MC-2026-CLIENT");
        em.persist(profilClient);
        agent = compte(Role.AGENT_TERRAIN);
        em.flush();
    }

    private Set<String> trouves(String filtres) throws Exception {
        JsonNode liste = json.readTree(mvc.perform(get("/api/v1/talents/recherche?" + filtres)
                        .header("Authorization", "Bearer " + jwt.generateToken(organisation)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        Set<String> prenoms = new HashSet<>();
        liste.forEach(t -> ids.forEach((prenom, id) -> { if (id.toString().equals(t.get("id").asText())) prenoms.add(prenom); }));
        assertFalse(liste.toString().contains("+22371"), "résultats anonymisés : aucun numéro");
        return prenoms;
    }

    @Test
    void laRechercheRecruteurFiltreEnBaseSurTousLesCriteres() throws Exception {
        // Compétence DOME à n'importe quel niveau : le domaine « Énergies » englobe la compétence de niveau 5.
        assertEquals(Set.of("Awa", "Ibrahim", "Kadia", "Oumar", "Fatou"), trouves("domeId=" + energies.getId()));
        assertEquals(Set.of("Seydou"), trouves("domeId=" + btp.getId()));
        // Statut de vérification.
        assertEquals(Set.of("Awa", "Ibrahim", "Oumar", "Fatou"), trouves("domeId=" + energies.getId() + "&verifie=true"));
        assertEquals(Set.of("Kadia"), trouves("etat=EN_COURS"));
        // Territoire à n'importe quel niveau ; la diaspora compte par sa région d'intervention.
        assertEquals(Set.of("Awa", "Ibrahim", "Kadia", "Oumar", "Fatou"), trouves("regionId=" + segou.getId()));
        assertEquals(Set.of("Awa", "Ibrahim", "Kadia", "Oumar"), trouves("regionId=" + cercleSegou.getId()));
        assertEquals(Set.of("Awa"), trouves("quartierId=" + q1.getId()));
        assertEquals(Set.of("Fatou"), trouves("diaspora=true"));
        // Le compte inactif n'apparaît jamais ; la pagination est faite par la base.
        assertFalse(trouves("").contains("Inactif"));
        assertEquals(2, json.readTree(mvc.perform(get("/api/v1/talents/recherche?size=2&page=0")
                .header("Authorization", "Bearer " + jwt.generateToken(organisation)))
                .andReturn().getResponse().getContentAsString()).size());
    }

    @Test
    void laProximiteNeMontreQueLesArtisansVerifiesDisponiblesEtTraceLesContacts() throws Exception {
        String jeton = "Bearer " + jwt.generateToken(client);
        JsonNode liste = json.readTree(mvc.perform(get("/api/v1/talents/proximite?communeId=" + segouCentre.getId()
                        + "&quartierId=" + q1.getId()).header("Authorization", jeton))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(2, liste.size(), "Awa (VALIDEE) et Ibrahim (TESTEE) ; ni Kadia (en cours), ni Oumar (option non activée), ni le compte inactif");
        assertEquals("Awa", liste.get(0).get("prenom").asText(), "le même quartier d'abord");
        assertTrue(liste.get(0).get("memeQuartier").asBoolean());
        assertFalse(liste.toString().contains("+22371"), "pas de numéro dans la liste");
        assertEquals("NomAwa".substring(0, 1) + ".", liste.get(0).get("initialeNom").asText());

        // Filtre par compétence DOME.
        assertEquals(0, json.readTree(mvc.perform(get("/api/v1/talents/proximite?communeId=" + segouCentre.getId()
                + "&domeId=" + btp.getId()).header("Authorization", jeton)).andReturn().getResponse().getContentAsString()).size());

        // Contact direct (D4) : numéro donné, consultation tracée, limite quotidienne.
        JsonNode contact = json.readTree(mvc.perform(post("/api/v1/talents/proximite/{id}/contact", ids.get("Awa"))
                .header("Authorization", jeton)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(contact.get("telephone").asText().startsWith("+22371"));
        assertEquals(1, contact.get("contactsRestantsAujourdhui").asInt());
        Long traces = em.createQuery("select count(c) from ConsultationProfil c where c.citoyen.id = :id", Long.class)
                .setParameter("id", ids.get("Awa")).getSingleResult();
        assertEquals(1L, traces, "le talent voit la consultation dans l'historique de son profil");

        mvc.perform(post("/api/v1/talents/proximite/{id}/contact", ids.get("Oumar")).header("Authorization", jeton))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/talents/proximite/{id}/contact", ids.get("Ibrahim")).header("Authorization", jeton))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/talents/proximite/{id}/contact", ids.get("Awa")).header("Authorization", jeton))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void laProximiteExigeLaPermissionEtUneCommune() throws Exception {
        mvc.perform(get("/api/v1/talents/proximite?communeId=" + segouCentre.getId())
                .header("Authorization", "Bearer " + jwt.generateToken(agent))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/talents/proximite")
                .header("Authorization", "Bearer " + jwt.generateToken(client))).andExpect(status().isBadRequest());
    }
}
