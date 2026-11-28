package odk.malicompetences.backend.testnumerique.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.entity.FamilleProfessionnelle;
import odk.malicompetences.backend.testnumerique.entity.PropositionReponse;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;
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

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bout en bout (§4.2 + §4.3) : un citoyen déclare une compétence, passe un QCM chronométré tiré au hasard,
 * obtient automatiquement le badge TESTEE, et le journal de validation trace chaque étape.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QcmChronometreBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur compte;
    private String jeton;
    private Competence competence;
    private TestNumerique test;
    /** Bonne proposition de chaque question de la banque. */
    private final Map<UUID, UUID> bonnes = new HashMap<>();

    @BeforeEach
    void preparer() {
        FamilleProfessionnelle secteur = new FamilleProfessionnelle();
        secteur.setNom("Énergies renouvelables");
        em.persist(secteur);
        Metier metier = new Metier();
        metier.setNom("Technicien solaire");
        odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle familleMetier = new odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle();
        familleMetier.setNom("Famille " + java.util.UUID.randomUUID());
        familleMetier.setParent(secteur);
        em.persist(familleMetier);
        metier.setParent(familleMetier);
        em.persist(metier);
        competence = new odk.malicompetences.backend.competence.entity.CompetenceOperationnelle();
        competence.setNom("Dimensionner un parc de batteries");
        competence.setParent(metier);
        em.persist(competence);

        test = new TestNumerique();
        test.setCompetence(competence);
        test.setTitre("Dimensionnement batteries");
        test.setDureeMinutes(10);
        test.setNombreQuestions(3);
        em.persist(test);
        for (int i = 0; i < 5; i++) {
            Question q = new Question();
            q.setTest(test);
            q.setTexte("Question " + i);
            q.setType(TypeQuestion.CHOIX_MULTIPLE);
            q.setOrdre(i);
            em.persist(q);
            for (boolean correcte : new boolean[]{true, false}) {
                PropositionReponse p = new PropositionReponse();
                p.setQuestion(q);
                p.setTexte(correcte ? "Bonne" : "Mauvaise");
                p.setCorrecte(correcte);
                em.persist(p);
                if (correcte) bonnes.put(q.getId(), p.getId());
            }
        }

        compte = new Utilisateur();
        compte.setTelephone("+22376543210");
        compte.setPasswordHash("non-utilise");
        compte.setRole(Role.CITOYEN);
        compte.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(compte);
        Citoyen citoyen = new Citoyen();
        citoyen.setUtilisateur(compte);
        citoyen.setNom("Coulibaly");
        citoyen.setPrenom("Fanta");
        citoyen.setCodePasseport("MC-2026-ABC123");
        em.persist(citoyen);
        em.flush();
        jeton = "Bearer " + jwt.generateToken(compte);
    }

    private JsonNode lire(String corps) throws Exception {
        return json.readTree(corps);
    }

    @Test
    void passageCompletDUnQcmChronometre() throws Exception {
        // 1. Déclaration de la compétence : NON_VERIFIEE.
        JsonNode declaree = lire(mvc.perform(post("/api/v1/citoyens/{id}/competences", compte.getId())
                        .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"competenceId\":\"" + competence.getId() + "\",\"niveau\":\"INTERMEDIAIRE\",\"pratiqueActuelle\":true}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        UUID ccId = UUID.fromString(declaree.get("id").asText());
        assertEquals("NON_VERIFIEE", declaree.get("etat").asText());
        assertTrue(declaree.get("pratiqueActuelle").asBoolean());

        // 2. Le candidat ne peut pas lire la banque complète.
        mvc.perform(get("/api/v1/tests-numeriques/{id}/questions", test.getId()).header("Authorization", jeton))
                .andExpect(status().isForbidden());

        // 3. Démarrage : 3 questions tirées parmi 5, sans les bonnes réponses, avec une échéance.
        String corpsSession = mvc.perform(post("/api/v1/tests-numeriques/{id}/sessions", test.getId())
                        .header("Authorization", jeton))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertFalse(corpsSession.contains("correcte"), "Les bonnes réponses ne doivent jamais être envoyées");
        JsonNode session = lire(corpsSession);
        assertEquals(3, session.get("questions").size());
        assertEquals(10, session.get("dureeMinutes").asInt());
        assertNotNull(session.get("echeance").asText());

        // Redemander la session renvoie la même (connexion instable).
        JsonNode reprise = lire(mvc.perform(post("/api/v1/tests-numeriques/{id}/sessions", test.getId())
                .header("Authorization", jeton)).andReturn().getResponse().getContentAsString());
        assertEquals(session.get("id").asText(), reprise.get("id").asText());

        // 4. Bonnes réponses aux questions tirées → réussi, corrigé côté serveur.
        Map<String, List<String>> reponses = new HashMap<>();
        session.get("questions").forEach(q -> {
            UUID id = UUID.fromString(q.get("id").asText());
            reponses.put(id.toString(), List.of(bonnes.get(id).toString()));
        });
        JsonNode resultat = lire(mvc.perform(post("/api/v1/tests-numeriques/sessions/{sid}/reponses", session.get("id").asText())
                        .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("reponses", reponses))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(resultat.get("reussi").asBoolean());
        assertEquals(100.0, resultat.get("score").asDouble());

        // 5. Badge « Compétence Testée » attribué automatiquement.
        em.flush();
        em.clear();
        assertEquals(EtatCompetence.TESTEE, em.find(CitoyenCompetence.class, ccId).getEtat());

        // 6. Une session remise ne se remet pas deux fois.
        mvc.perform(post("/api/v1/tests-numeriques/sessions/{sid}/reponses", session.get("id").asText())
                        .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("reponses", reponses))))
                .andExpect(status().isConflict());

        // 7. Journal : déclaration (par le citoyen) puis test réussi (par le système, sans intervention humaine).
        JsonNode journal = lire(mvc.perform(get("/api/v1/citoyen-competences/{id}/journal", ccId)
                        .header("Authorization", jeton))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(2, journal.size());
        assertEquals("DECLARATION", journal.get(0).get("action").asText());
        assertEquals(compte.getId().toString(), journal.get(0).get("auteurId").asText());
        assertEquals("TEST_REUSSI", journal.get(1).get("action").asText());
        assertEquals("TEST_NUMERIQUE", journal.get(1).get("methode").asText());
        assertEquals("NON_VERIFIEE", journal.get(1).get("etatAvant").asText());
        assertEquals("TESTEE", journal.get(1).get("etatApres").asText());
        assertTrue(journal.get(1).get("auteurId").isNull());
    }

    @Test
    void sansSessionOuverteLAncienEndpointDeRemiseEstRefuse() throws Exception {
        mvc.perform(post("/api/v1/citoyens/{id}/competences", compte.getId())
                .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"competenceId\":\"" + competence.getId() + "\",\"niveau\":\"DEBUTANT\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/tests-numeriques/{id}/resultats", test.getId())
                        .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"citoyenId\":\"" + compte.getId() + "\",\"reponses\":{}}"))
                .andExpect(status().isConflict());
    }

    @Test
    void leJournalDUnAutreCitoyenEstInaccessible() throws Exception {
        String corps = mvc.perform(post("/api/v1/citoyens/{id}/competences", compte.getId())
                .header("Authorization", jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"competenceId\":\"" + competence.getId() + "\",\"niveau\":\"DEBUTANT\"}"))
                .andReturn().getResponse().getContentAsString();
        String ccId = lire(corps).get("id").asText();

        Utilisateur autre = new Utilisateur();
        autre.setTelephone("+22376543299");
        autre.setPasswordHash("non-utilise");
        autre.setRole(Role.CITOYEN);
        autre.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(autre);
        em.flush();

        mvc.perform(get("/api/v1/citoyen-competences/{id}/journal", ccId)
                        .header("Authorization", "Bearer " + jwt.generateToken(autre)))
                .andExpect(status().isForbidden());
    }
}
