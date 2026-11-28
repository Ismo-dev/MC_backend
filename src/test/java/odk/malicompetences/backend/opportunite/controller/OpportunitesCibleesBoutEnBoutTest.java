package odk.malicompetences.backend.opportunite.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.notification.repository.NotificationDestinataireRepository;
import odk.malicompetences.backend.opportunite.entity.CategorieOpportunite;
import odk.malicompetences.backend.opportunite.entity.Opportunite;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;
import odk.malicompetences.backend.opportunite.entity.TypeOpportunite;
import odk.malicompetences.backend.opportunite.service.ArchivageOpportunites;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Opportunités ciblées par région et secteur, archivage automatique (cahier des charges v2.0, §4.6). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OpportunitesCibleesBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    @Autowired private ArchivageOpportunites archivage;
    @Autowired private NotificationDestinataireRepository notifications;
    private final ObjectMapper json = new ObjectMapper();

    private BrancheActivite agro, energie;
    private Territoire segou, sikasso;
    private CategorieOpportunite formation;
    private Utilisateur superAdmin, irrigant, solaire;

    private BrancheActivite secteur(String nom) {
        BrancheActivite s = new BrancheActivite();
        s.setNom(nom);
        em.persist(s);
        return s;
    }

    private Territoire region(String nom) {
        Territoire r = new Territoire();
        r.setNom(nom);
        em.persist(r);
        return r;
    }

    private Utilisateur citoyen(String tel, String nom, BrancheActivite secteurCompetence) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(tel);
        u.setPasswordHash("non-utilise");
        u.setRole(Role.CITOYEN);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(u);
        Citoyen c = new Citoyen();
        c.setUtilisateur(u);
        c.setNom(nom);
        c.setPrenom("Test");
        c.setCodePasseport("MC-2026-" + tel.substring(tel.length() - 6));
        em.persist(c);
        Metier metier = new Metier();
        metier.setNom("Métier " + nom);
        odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle familleMetier = new odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle();
        familleMetier.setNom("Famille " + java.util.UUID.randomUUID());
        FamilleProfessionnelle famille = new FamilleProfessionnelle();
        famille.setNom("Famille N2 " + java.util.UUID.randomUUID());
        famille.setParent(secteurCompetence);
        em.persist(famille);
        familleMetier.setParent(famille);
        em.persist(familleMetier);
        metier.setParent(familleMetier);
        em.persist(metier);
        Competence competence = new odk.malicompetences.backend.competence.entity.CompetenceOperationnelle();
        competence.setNom("Compétence " + nom);
        competence.setParent(metier);
        em.persist(competence);
        CitoyenCompetence cc = new CitoyenCompetence();
        cc.setCitoyen(c);
        cc.setCompetence(competence);
        cc.setNiveau(NiveauCompetence.INTERMEDIAIRE);
        cc.setEtat(EtatCompetence.NON_VERIFIEE);
        cc.setDateDeclaration(LocalDateTime.now());
        em.persist(cc);
        return u;
    }

    private Opportunite annonce(String titre, BrancheActivite s, Territoire r, LocalDate expiration) {
        Opportunite o = new Opportunite();
        o.setCategorie(formation);
        o.setTitre(titre);
        o.setDescription("Description");
        o.setType(TypeOpportunite.FORMATION_GRATUITE);
        o.setStatut(StatutOpportunite.PUBLIEE);
        o.setDatePublication(LocalDateTime.now());
        o.setDateExpiration(expiration);
        o.setSecteur(s);
        o.setRegion(r);
        em.persist(o);
        return o;
    }

    private List<String> titres(String url, Utilisateur u) throws Exception {
        var requete = get(url);
        if (u != null) requete = requete.header("Authorization", "Bearer " + jwt.generateToken(u));
        JsonNode liste = json.readTree(mvc.perform(requete).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        List<String> titres = new ArrayList<>();
        liste.forEach(n -> titres.add((n.has("opportunite") ? n.get("opportunite") : n).get("titre").asText()));
        return titres;
    }

    @BeforeEach
    void preparer() {
        agro = secteur("Agro-industrie");
        energie = secteur("Énergies renouvelables");
        segou = region("Ségou");
        sikasso = region("Sikasso");
        formation = new CategorieOpportunite();
        formation.setNom("Formation");
        em.persist(formation);
        superAdmin = new Utilisateur();
        superAdmin.setTelephone("+22390000099");
        superAdmin.setPasswordHash("non-utilise");
        superAdmin.setRole(Role.SUPER_ADMIN);
        em.persist(superAdmin);
        irrigant = citoyen("+22370000011", "Irrigant", agro);
        solaire = citoyen("+22370000012", "Solaire", energie);

        annonce("Nationale tous secteurs", null, null, null);
        annonce("Irrigation à Ségou", agro, segou, null);
        annonce("Solaire à Sikasso", energie, sikasso, null);
        annonce("Expirée hier", agro, null, LocalDate.now().minusDays(1));
        em.flush();
    }

    @Test
    void laListePubliqueSeFiltreParSecteurEtParRegion() throws Exception {
        assertEquals(java.util.Set.of("Nationale tous secteurs", "Irrigation à Ségou"),
                new java.util.HashSet<>(titres("/api/v1/opportunites?secteurId=" + agro.getId(), null)),
                "le secteur demandé + les annonces tous secteurs, sans l'annonce expirée");
        List<String> sikassoSeul = titres("/api/v1/opportunites?regionId=" + sikasso.getId(), null);
        assertTrue(sikassoSeul.contains("Solaire à Sikasso"));
        assertTrue(sikassoSeul.contains("Nationale tous secteurs"), "une annonce nationale reste visible partout");
        assertFalse(sikassoSeul.contains("Irrigation à Ségou"));
        assertFalse(titres("/api/v1/opportunites", null).contains("Expirée hier"));
    }

    @Test
    void pourMoiNeProposeQueLesAnnoncesDeMesSecteurs() throws Exception {
        List<String> pourIrrigant = titres("/api/v1/opportunites/pour-moi", irrigant);
        assertTrue(pourIrrigant.contains("Irrigation à Ségou"));
        assertTrue(pourIrrigant.contains("Nationale tous secteurs"));
        assertFalse(pourIrrigant.contains("Solaire à Sikasso"));
    }

    @Test
    void uneAnnonceSectorielleNationaleAlerteSeulementLeSecteur() throws Exception {
        mvc.perform(post("/api/v1/opportunites").header("Authorization", "Bearer " + jwt.generateToken(superAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categorieId\":\"" + formation.getId() + "\",\"titre\":\"Bourse solaire\","
                                + "\"description\":\"Bourse\",\"statut\":\"PUBLIEE\",\"type\":\"BOURSE\","
                                + "\"secteurId\":\"" + energie.getId() + "\"}"))
                .andExpect(status().isCreated());
        em.flush();
        assertEquals(1, notifications.findByUtilisateurIdOrderByDateReceptionDesc(solaire.getId()).size());
        assertTrue(notifications.findByUtilisateurIdOrderByDateReceptionDesc(irrigant.getId()).isEmpty());
    }

    @Test
    void lArchivageAutomatiqueRangeLesAnnoncesExpirees() {
        assertEquals(1, archivage.archiverExpirees());
        em.flush();
        em.clear();
        Opportunite expiree = em.createQuery("select o from Opportunite o where o.titre = 'Expirée hier'", Opportunite.class)
                .getSingleResult();
        assertEquals(StatutOpportunite.ARCHIVEE, expiree.getStatut());
    }
}
