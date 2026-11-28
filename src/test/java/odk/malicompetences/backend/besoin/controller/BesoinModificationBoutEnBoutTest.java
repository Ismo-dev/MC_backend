package odk.malicompetences.backend.besoin.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.BrancheActivite;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.CompetenceOperationnelle;
import odk.malicompetences.backend.competence.entity.FamilleProfessionnelle;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Publier un brouillon (PUT avec la même liste de compétences) : les anciennes lignes doivent être supprimées
 * avant l'insertion des nouvelles, sinon la contrainte d'unicité (besoin, compétence) répond 409.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BesoinModificationBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    @Autowired private org.springframework.transaction.support.TransactionTemplate tx;
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void publierUnBrouillonEnGardantSesCompetences() throws Exception {
        record Donnees(Utilisateur u, UUID competenceId) {}
        Donnees d = tx.execute(s -> {
            Utilisateur u = new Utilisateur();
            u.setTelephone("+22371" + (100_000 + (int) (Math.random() * 899_999)));
            u.setPasswordHash("non-utilise");
            u.setRole(Role.ORGANISATION);
            u.setTelephoneVerifieLe(LocalDateTime.now());
            em.persist(u);
            Organisation o = new Organisation();
            o.setUtilisateur(u);
            o.setNom("Sahel Énergies");
            o.setStatut(StatutOrganisation.APPROUVEE);
            em.persist(o);
            BrancheActivite secteur = new BrancheActivite();
            secteur.setNom("Énergie " + UUID.randomUUID());
            em.persist(secteur);
            FamilleProfessionnelle famille = new FamilleProfessionnelle();
            famille.setNom("Famille " + UUID.randomUUID());
            famille.setParent(secteur);
            em.persist(famille);
            SousFamilleProfessionnelle sousFamille = new SousFamilleProfessionnelle();
            sousFamille.setNom("Sous-famille " + UUID.randomUUID());
            sousFamille.setParent(famille);
            em.persist(sousFamille);
            Metier metier = new Metier();
            metier.setNom("Électricien " + UUID.randomUUID());
            metier.setParent(sousFamille);
            em.persist(metier);
            Competence c = new CompetenceOperationnelle();
            c.setNom("Installation photovoltaïque " + UUID.randomUUID());
            c.setParent(metier);
            em.persist(c);
            return new Donnees(u, c.getId());
        });
        String bearer = "Bearer " + jwt.generateToken(d.u());
        String corps = """
                {"organisationId":"%s","titre":"Électriciens","statut":"%s",
                 "competences":[{"competenceId":"%s","niveauMinimum":"INTERMEDIAIRE","quantite":%d}]}""";

        String cree = mvc.perform(post("/api/v1/besoins").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.formatted(d.u().getId(), "BROUILLON", d.competenceId(), 2)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = json.readTree(cree).get("id").asText();

        String publie = mvc.perform(put("/api/v1/besoins/{id}", id).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.formatted(d.u().getId(), "OUVERT", d.competenceId(), 3)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode besoin = json.readTree(publie);
        assertEquals("OUVERT", besoin.get("statut").asText());
        assertEquals(1, besoin.get("competences").size());
        assertEquals(3, besoin.get("competences").get(0).get("quantite").asInt());
    }
}
