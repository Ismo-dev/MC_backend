package odk.malicompetences.backend.cohorte.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.cohorte.repository.CohorteRepository;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.messagerie.entity.MessageSortant;
import odk.malicompetences.backend.messagerie.repository.MessageSortantRepository;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.repository.ValidationLogRepository;
import odk.malicompetences.backend.validation.repository.ValidationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Import par cohorte de bout en bout (cahier des charges v2.0, cohort:bulk_import et §4.3). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CohorteBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    @Autowired private UtilisateurRepository utilisateurs;
    @Autowired private CohorteRepository cohortes;
    @Autowired private CitoyenCompetenceRepository citoyenCompetences;
    @Autowired private ValidationRepository validations;
    @Autowired private ValidationLogRepository journal;
    @Autowired private MessageSortantRepository file;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur superAdmin;
    private Utilisateur organisation;
    private Utilisateur citoyenExistant;
    private Competence competence;

    private Utilisateur compte(String telephone, Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(telephone);
        u.setPasswordHash("non-utilise");
        u.setRole(role);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(u);
        return u;
    }

    private String bearer(Utilisateur u) {
        return "Bearer " + jwt.generateToken(u);
    }

    @BeforeEach
    void preparer() {
        FamilleProfessionnelle secteur = new FamilleProfessionnelle();
        secteur.setNom("Agro-industrie");
        em.persist(secteur);
        Metier metier = new Metier();
        metier.setNom("Irrigant");
        odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle familleMetier = new odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle();
        familleMetier.setNom("Famille " + java.util.UUID.randomUUID());
        familleMetier.setParent(secteur);
        em.persist(familleMetier);
        metier.setParent(familleMetier);
        em.persist(metier);
        competence = new odk.malicompetences.backend.competence.entity.CompetenceOperationnelle();
        competence.setNom("Installer un système goutte-à-goutte");
        competence.setParent(metier);
        em.persist(competence);

        superAdmin = compte("+22390000001", Role.SUPER_ADMIN);
        organisation = compte("+22390000002", Role.ORGANISATION);
        Organisation org = new Organisation();
        org.setUtilisateur(organisation);
        org.setNom("Coopérative Office du Niger");
        org.setStatut(StatutOrganisation.APPROUVEE);
        em.persist(org);

        citoyenExistant = compte("+22370000001", Role.CITOYEN);
        Citoyen citoyen = new Citoyen();
        citoyen.setUtilisateur(citoyenExistant);
        citoyen.setNom("Traoré");
        citoyen.setPrenom("Aminata");
        citoyen.setCodePasseport("MC-2026-AAA111");
        em.persist(citoyen);
        em.flush();
    }

    private static final String FICHIER = """
            telephone;nom;prenom;email;niveau
            +22370000001;Traoré;Aminata;;EXPERT
            76000002;Diarra;Seydou;;
            12;Mauvais;Numéro;;
            76000002;Doublon;Ligne;;
            76000003;;SansNom;;
            """;

    private MockMultipartHttpServletRequestBuilder importer(boolean simulation) {
        return (MockMultipartHttpServletRequestBuilder) multipart("/api/v1/cohortes/import")
                .file(new MockMultipartFile("fichier", "cohorte.csv", "text/csv", FICHIER.getBytes(StandardCharsets.UTF_8)))
                .param("competenceId", competence.getId().toString())
                .param("intitule", "Promotion irrigation 2026")
                .param("niveau", "INTERMEDIAIRE")
                .param("simulation", String.valueOf(simulation))
                .header("Authorization", bearer(organisation));
    }

    private void deleguerImport() throws Exception {
        mvc.perform(post("/api/v1/admin/utilisateurs/{id}/permissions", organisation.getId())
                        .header("Authorization", bearer(superAdmin)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permission\":\"cohort:bulk_import\",\"organisationId\":\"" + organisation.getId() + "\"}"))
                .andExpect(status().isCreated());
    }

    private String codeActivation() {
        MessageSortant message = file.findAll().stream()
                .filter(m -> "CONSENTEMENT_COHORTE".equals(m.getObjet())).findFirst().orElseThrow();
        Matcher m = Pattern.compile("code (\\d{6})").matcher(message.getContenu());
        assertTrue(m.find());
        return m.group(1);
    }

    @Test
    void importComplet() throws Exception {
        // Sans délégation : refusé.
        mvc.perform(importer(false)).andExpect(status().isForbidden());
        deleguerImport();

        // Simulation : compte rendu exact, rien d'enregistré.
        JsonNode simulation = json.readTree(mvc.perform(importer(true)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertTrue(simulation.get("simulation").asBoolean());
        assertEquals(5, simulation.get("lignes").asInt());
        assertEquals(2, simulation.get("importes").asInt());
        assertEquals(1, simulation.get("nouveauxComptes").asInt());
        assertEquals(3, simulation.get("erreurs").size());
        assertEquals(4, simulation.get("erreurs").get(0).get("ligne").asInt());
        assertTrue(simulation.get("erreurs").get(1).get("message").asText().contains("double"));
        assertTrue(cohortes.findAll().isEmpty());

        // Import réel.
        JsonNode rapport = json.readTree(mvc.perform(importer(false)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        UUID cohorteId = UUID.fromString(rapport.get("cohorteId").asText());
        em.flush();
        em.clear();

        // Personne déjà inscrite : compétence VALIDEE « Certifié par Organisation », tracée, informée.
        CitoyenCompetence ccExistant = citoyenCompetences
                .findByCitoyenIdAndCompetenceId(citoyenExistant.getId(), competence.getId()).orElseThrow();
        assertEquals(EtatCompetence.VALIDEE, ccExistant.getEtat());
        assertEquals(NiveauCompetence.EXPERT, ccExistant.getNiveauValide(), "niveau précisé sur la ligne");
        var validation = validations.findByCitoyenCompetenceId(ccExistant.getId()).get(0);
        assertEquals(TypeValidation.COHORTE, validation.getType());
        assertEquals(StatutValidation.APPROUVEE, validation.getStatut());
        assertEquals(organisation.getId(), validation.getValideePar().getId());
        var trace = journal.findByCitoyenCompetenceIdOrderByCreeLeAsc(ccExistant.getId());
        assertEquals("COHORTE", trace.get(trace.size() - 1).getMethode());
        assertEquals(organisation.getId(), trace.get(trace.size() - 1).getAuteurId());
        assertTrue(trace.get(trace.size() - 1).getMotif().contains("Coopérative Office du Niger"));
        assertTrue(file.findAll().stream().anyMatch(m -> "CERTIFICATION_COHORTE".equals(m.getObjet())));

        // Personne inconnue : compte créé inactif, certifié, en attente de son consentement.
        Utilisateur nouveau = utilisateurs.findByTelephone("+22376000002").orElseThrow();
        assertFalse(nouveau.isActif());
        assertEquals(organisation.getId(), nouveau.getCreePar().getId());
        assertEquals(EtatCompetence.VALIDEE, citoyenCompetences
                .findByCitoyenIdAndCompetenceId(nouveau.getId(), competence.getId()).orElseThrow().getEtat());

        // Elle active elle-même son compte avec le code reçu (mauvais code d'abord).
        String code = codeActivation();
        String faux = code.equals("000000") ? "111111" : "000000";
        mvc.perform(post("/api/v1/auth/activation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiant\":\"76000002\",\"code\":\"" + faux + "\",\"motDePasse\":\"mon-mot-de-passe\"}"))
                .andExpect(status().isBadRequest());
        JsonNode session = json.readTree(mvc.perform(post("/api/v1/auth/activation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiant\":\"76000002\",\"code\":\"" + code + "\",\"motDePasse\":\"mon-mot-de-passe\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertFalse(session.get("token").asText().isBlank(), "l'activation ouvre la session");
        Utilisateur active = utilisateurs.findByTelephone("+22376000002").orElseThrow();
        assertTrue(active.isActif());
        assertNotNull(active.getConsentementRecueilliLe());

        // Membres de la cohorte (l'organisation) ; une autre organisation ne la voit pas.
        JsonNode membres = json.readTree(mvc.perform(get("/api/v1/cohortes/{id}/membres", cohorteId)
                        .header("Authorization", bearer(organisation)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(2, membres.size());
        assertTrue(membres.get(1).get("nouveauCompte").asBoolean());
        assertTrue(membres.get(1).get("compteActif").asBoolean());
        assertFalse(membres.get(0).get("telephoneMasque").asText().contains("70000001"));

        Utilisateur autreOrg = compte("+22390000003", Role.ORGANISATION);
        em.flush();
        mvc.perform(get("/api/v1/cohortes/{id}/membres", cohorteId).header("Authorization", bearer(autreOrg)))
                .andExpect(status().isForbidden());   // pas de cohort:bulk_import
    }

    /** Décision D8 (option B) : l'inscription par soi-même reprend le compte en attente, certifications comprises. */
    @Test
    void lInscriptionParSoiMemeReprendLeCompteEnAttente() throws Exception {
        deleguerImport();
        mvc.perform(importer(false)).andExpect(status().isCreated());
        em.flush();
        Utilisateur enAttente = utilisateurs.findByTelephone("+22376000002").orElseThrow();
        // La personne s'inscrit plus tard (le code de l'import date de plus d'une minute).
        em.createNativeQuery("UPDATE code_consentement SET cree_le = :avant")
                .setParameter("avant", LocalDateTime.now().minusMinutes(5)).executeUpdate();
        em.clear();
        long comptes = utilisateurs.count();
        String inscription = "{\"telephone\":\"76000002\",\"password\":\"mon-mot-de-passe\",\"nom\":\"Diarra\","
                + "\"prenom\":\"Seydou\",\"sexe\":\"HOMME\",\"conditionsAcceptees\":true}";

        JsonNode reponse = json.readTree(mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(inscription))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertTrue(reponse.get("compteEnAttente").asBoolean());
        assertEquals(enAttente.getId().toString(), reponse.get("utilisateurId").asText());
        assertEquals(comptes, utilisateurs.count(), "aucun nouveau compte");

        // Deuxième demande dans la minute : même réponse, pas de second message.
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(inscription))
                .andExpect(status().isCreated());
        var messages = file.findAll().stream().filter(m -> "REPRISE_COMPTE".equals(m.getObjet())).toList();
        assertEquals(1, messages.size());
        Matcher m = Pattern.compile("code[^0-9]*(\\d{6})").matcher(messages.get(0).getContenu());
        assertTrue(m.find());

        mvc.perform(post("/api/v1/auth/activation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiant\":\"76000002\",\"code\":\"" + m.group(1)
                                + "\",\"motDePasse\":\"mon-mot-de-passe\"}"))
                .andExpect(status().isOk());
        em.flush();
        em.clear();
        Utilisateur active = utilisateurs.findByTelephone("+22376000002").orElseThrow();
        assertTrue(active.isActif());
        assertEquals(EtatCompetence.VALIDEE, citoyenCompetences
                .findByCitoyenIdAndCompetenceId(active.getId(), competence.getId()).orElseThrow().getEtat(),
                "la certification de cohorte est conservée");

        // Une fois activé, le numéro est de nouveau « déjà utilisé ».
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(inscription))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void unCompteDejaActifNePeutPasEtreReactive() throws Exception {
        mvc.perform(post("/api/v1/auth/activation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifiant\":\"70000001\",\"code\":\"123456\",\"motDePasse\":\"mon-mot-de-passe\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void leModeleCsvEstTelechargeable() throws Exception {
        deleguerImport();
        String modele = mvc.perform(get("/api/v1/cohortes/modele.csv").header("Authorization", bearer(organisation)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(modele.contains("telephone;nom;prenom;email;niveau"));
    }
}
