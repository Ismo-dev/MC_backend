package odk.malicompetences.backend.auth.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.messagerie.entity.MessageSortant;
import odk.malicompetences.backend.messagerie.repository.MessageSortantRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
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
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Enrôlement assisté de bout en bout (cahier des charges v2.0, §4.1) : le code de consentement est lu dans la file
 * de messages, comme le citoyen le recevrait par WhatsApp/SMS, puis saisi par l'agent.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EnrolementAssisteBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwt;
    @Autowired private UtilisateurRepository utilisateurs;
    @Autowired private MessageSortantRepository file;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur agent;

    private Utilisateur compte(String telephone, Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(telephone);
        u.setPasswordHash("non-utilise");
        u.setRole(role);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        return utilisateurs.saveAndFlush(u);
    }

    private String bearer(Utilisateur u) {
        return "Bearer " + jwt.generateToken(u);
    }

    @BeforeEach
    void setUp() {
        agent = compte("+22366000001", Role.AGENT_TERRAIN);
    }

    private JsonNode enroler() throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/agent/inscriptions").header("Authorization", bearer(agent))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telephone\":\"70112233\",\"nom\":\"Keïta\",\"prenom\":\"Moussa\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    /** Le code tel que le citoyen le reçoit : dernier message de consentement en file. */
    private String codeRecu() {
        MessageSortant message = file.findAll().stream()
                .filter(m -> "CONSENTEMENT".equals(m.getObjet()) && m.getContenu() != null)
                .reduce((a, b) -> b).orElseThrow();
        Matcher m = Pattern.compile("(\\d{6})").matcher(message.getContenu());
        assertTrue(m.find());
        return m.group(1);
    }

    private org.springframework.test.web.servlet.ResultActions confirmer(UUID id, String code, Utilisateur par) throws Exception {
        return mvc.perform(post("/api/v1/agent/inscriptions/{id}/consentement", id).header("Authorization", bearer(par))
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code + "\"}"));
    }

    @Test
    void leCompteNeSActiveQuAvecLeCodeRecuParLeCitoyen() throws Exception {
        JsonNode reponse = enroler();
        UUID id = UUID.fromString(reponse.get("utilisateurId").asText());
        assertEquals("EN_ATTENTE_CONSENTEMENT", reponse.get("statut").asText());
        assertFalse(reponse.get("codeEnvoyeA").asText().contains("112233"), "le numéro doit être masqué");

        Utilisateur cree = utilisateurs.findById(id).orElseThrow();
        assertFalse(cree.isActif(), "le compte reste inactif tant que le citoyen n'a pas consenti");
        assertNull(cree.getConsentementRecueilliLe());
        assertEquals(agent.getId(), cree.getCreePar().getId());

        String code = codeRecu();
        String faux = code.equals("000000") ? "111111" : "000000";
        confirmer(id, faux, agent).andExpect(status().isBadRequest());

        // Un autre agent ne peut pas terminer l'enrôlement commencé par un collègue.
        confirmer(id, code, compte("+22366000002", Role.AGENT_TERRAIN)).andExpect(status().isForbidden());

        JsonNode active = json.readTree(confirmer(id, code, agent).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertEquals("ACTIF", active.get("statut").asText());

        Utilisateur apres = utilisateurs.findById(id).orElseThrow();
        assertTrue(apres.isActif());
        assertNotNull(apres.getConsentementRecueilliLe());
        assertNotNull(apres.getConditionsAccepteesLe());
        assertNotNull(apres.getTelephoneVerifieLe(), "le code reçu prouve la possession du numéro");

        // Le consentement ne se donne qu'une fois ; le citoyen est informé de la suite.
        confirmer(id, code, agent).andExpect(status().isConflict());
        assertTrue(file.findAll().stream().anyMatch(m -> "ENROLEMENT_CONFIRME".equals(m.getObjet())));
    }

    @Test
    void unRenvoiDeCodeTropRapprocheEstRefuse() throws Exception {
        UUID id = UUID.fromString(enroler().get("utilisateurId").asText());
        mvc.perform(post("/api/v1/agent/inscriptions/{id}/consentement/renvoi", id).header("Authorization", bearer(agent)))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void lesCodesOtpPartentEnFilePourLeCanalTelephone() throws Exception {
        enroler();
        MessageSortant consentement = file.findAll().stream()
                .filter(m -> "CONSENTEMENT".equals(m.getObjet())).findFirst().orElseThrow();
        assertEquals("+22370112233", consentement.getDestinataire());
        assertNotNull(consentement.getExpireLe(), "un code périmé ne doit pas être envoyé");
    }
}
