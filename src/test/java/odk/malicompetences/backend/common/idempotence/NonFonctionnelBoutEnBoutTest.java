package odk.malicompetences.backend.common.idempotence;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.entity.TypePreuve;
import odk.malicompetences.backend.territoire.entity.Territoire;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Exigences non fonctionnelles (cahier des charges v2.0, §5) de bout en bout. */
@SpringBootTest(properties = {
        "app.media.storage-directory=${java.io.tmpdir}/malicompetences-test-medias",
        "app.media.signature-secret=cle-de-signature-des-tests-32-caracteres"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NonFonctionnelBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur proprietaire, autre, evaluateur;
    private Competence competence;
    private CitoyenCompetence cc;
    private String fichier;

    private Utilisateur citoyen(String tel) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(tel);
        u.setPasswordHash("non-utilise");
        u.setRole(Role.CITOYEN);
        u.setTelephoneVerifieLe(LocalDateTime.now());
        em.persist(u);
        Citoyen c = new Citoyen();
        c.setUtilisateur(u);
        c.setNom("Nom");
        c.setPrenom("Prénom");
        c.setCodePasseport("MC-2026-" + tel.substring(tel.length() - 6));
        em.persist(c);
        return u;
    }

    private String bearer(Utilisateur u) {
        return "Bearer " + jwt.generateToken(u);
    }

    @BeforeEach
    void preparer() throws Exception {
        FamilleProfessionnelle s = new FamilleProfessionnelle();
        s.setNom("BTP");
        em.persist(s);
        Metier m = new Metier();
        m.setNom("Maçon");
        odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle familleM = new odk.malicompetences.backend.competence.entity.SousFamilleProfessionnelle();
        familleM.setNom("Famille " + java.util.UUID.randomUUID());
        familleM.setParent(s);
        em.persist(familleM);
        m.setParent(familleM);
        em.persist(m);
        competence = new odk.malicompetences.backend.competence.entity.CompetenceOperationnelle();
        competence.setNom("Monter un mur porteur");
        competence.setParent(m);
        em.persist(competence);
        Territoire r = new Territoire();
        r.setNom("Mopti");
        em.persist(r);

        proprietaire = citoyen("+22371000001");
        proprietaire.setPasswordHash(passwordEncoder.encode("mon-mot-de-passe"));
        autre = citoyen("+22371000002");
        evaluateur = citoyen("+22371000003");

        cc = new CitoyenCompetence();
        cc.setCitoyen(em.find(Citoyen.class, proprietaire.getId()));
        cc.setCompetence(competence);
        cc.setNiveau(NiveauCompetence.EXPERT);
        cc.setEtat(EtatCompetence.EN_COURS);
        cc.setDateDeclaration(LocalDateTime.now());
        em.persist(cc);

        // Un justificatif déposé : le fichier sur disque et sa preuve.
        fichier = UUID.randomUUID() + ".pdf";
        Path dossier = Path.of(System.getProperty("java.io.tmpdir"), "malicompetences-test-medias");
        Files.createDirectories(dossier);
        Files.writeString(dossier.resolve(fichier), "%PDF-1.4 attestation");
        Preuve preuve = new Preuve();
        preuve.setCitoyenCompetence(cc);
        preuve.setType(TypePreuve.ATTESTATION);
        preuve.setTitre("Attestation");
        preuve.setFichierUrl("/api/v1/portfolio-medias/" + fichier);
        preuve.setDateDepot(LocalDateTime.now());
        em.persist(preuve);

        // Une demande d'évaluation confiée à l'évaluateur, sur cette preuve.
        Validation demande = new Validation();
        demande.setCitoyenCompetence(cc);
        demande.setPreuve(preuve);
        demande.setValideePar(evaluateur);
        demande.setType(TypeValidation.VALIDATION_PRATIQUE);
        demande.setStatut(StatutValidation.EN_ATTENTE);
        demande.setDateDemande(LocalDateTime.now());
        em.persist(demande);
        em.flush();
    }

    // ---------- URL signées temporaires

    @Test
    void unJustificatifNEstServiQueParUnLienSigne() throws Exception {
        MvcResult redirection = mvc.perform(get("/api/v1/portfolio-medias/{f}", fichier).header("Authorization", bearer(proprietaire)))
                .andExpect(status().isFound()).andReturn();
        String lien = redirection.getResponse().getHeader("Location");
        assertTrue(lien.startsWith("/api/v1/medias-signes/" + fichier + "?expire="));

        // Le lien signé fonctionne sans session…
        String contenu = mvc.perform(get(lien)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertEquals("%PDF-1.4 attestation", contenu);
        // … mais pas falsifié, ni sans signature, ni pour un autre fichier.
        mvc.perform(get(lien.replace("signature=", "signature=x"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/medias-signes/{f}?expire=9999999999&signature=abc", fichier)).andExpect(status().isNotFound());
        mvc.perform(get(lien.replace(fichier, UUID.randomUUID() + ".pdf"))).andExpect(status().isNotFound());
    }

    @Test
    void unAutreCitoyenNObtientPasDeLien() throws Exception {
        mvc.perform(get("/api/v1/portfolio-medias/{f}/lien-signe", fichier).header("Authorization", bearer(autre)))
                .andExpect(status().isForbidden());
    }

    @Test
    void lEvaluateurChargeDeLaDemandeOuvreLaPreuve() throws Exception {
        String corps = mvc.perform(get("/api/v1/portfolio-medias/{f}/lien-signe", fichier).header("Authorization", bearer(evaluateur)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String lien = json.readTree(corps).get("url").asText();
        mvc.perform(get(lien)).andExpect(status().isOk());
    }

    // ---------- Images compressées

    @Test
    void uneImageDePlusDe300KoEstRefusee() throws Exception {
        MockMultipartFile lourde = new MockMultipartFile("fichier", "photo.jpg", "image/jpeg", new byte[301 * 1024]);
        mvc.perform(multipart("/api/v1/citoyens/me/photo").file(lourde).header("Authorization", bearer(proprietaire)))
                .andExpect(status().isPayloadTooLarge());
    }

    // ---------- Cache hors-ligne du référentiel

    @Test
    void leReferentielSeMetEnCacheEtSeRevalide() throws Exception {
        MvcResult premiere = mvc.perform(get("/api/v1/regions"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "public, max-age=86400, must-revalidate"))
                .andReturn();
        String etag = premiere.getResponse().getHeader("ETag");
        assertNotNull(etag);
        mvc.perform(get("/api/v1/regions").header("If-None-Match", etag)).andExpect(status().isNotModified());
    }

    // ---------- Idempotence

    @Test
    void uneRequeteRenvoyeeAvecLaMemeCleNEstExecuteeQuUneFois() throws Exception {
        Competence autreCompetence = new odk.malicompetences.backend.competence.entity.CompetenceOperationnelle();
        autreCompetence.setNom("Lire un plan");
        autreCompetence.setParent(competence.getMetier());
        em.persist(autreCompetence);
        em.flush();
        String corps = "{\"competenceId\":\"" + autreCompetence.getId() + "\",\"niveau\":\"DEBUTANT\"}";
        String cle = UUID.randomUUID().toString();

        String premiere = mvc.perform(post("/api/v1/citoyens/{id}/competences", proprietaire.getId())
                        .header("Authorization", bearer(proprietaire)).header("Idempotency-Key", cle)
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        // Coupure réseau : le mobile renvoie la même requête avec la même clé.
        String rejouee = mvc.perform(post("/api/v1/citoyens/{id}/competences", proprietaire.getId())
                        .header("Authorization", bearer(proprietaire)).header("Idempotency-Key", cle)
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andReturn().getResponse().getContentAsString();

        assertEquals(json.readTree(premiere).get("id"), json.readTree(rejouee).get("id"));
        Long nombre = em.createQuery("select count(c) from CitoyenCompetence c where c.competence.id = :id", Long.class)
                .setParameter("id", autreCompetence.getId()).getSingleResult();
        assertEquals(1L, nombre, "la compétence n'est déclarée qu'une fois");

        // Même clé, autre contenu : refusé.
        mvc.perform(post("/api/v1/citoyens/{id}/competences", proprietaire.getId())
                        .header("Authorization", bearer(proprietaire)).header("Idempotency-Key", cle)
                        .contentType(MediaType.APPLICATION_JSON).content(corps.replace("DEBUTANT", "EXPERT")))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void uneReponseEnErreurNEstPasMemorisee() throws Exception {
        String cle = UUID.randomUUID().toString();
        String corps = "{\"competenceId\":\"" + UUID.randomUUID() + "\",\"niveau\":\"DEBUTANT\"}";
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/v1/citoyens/{id}/competences", proprietaire.getId())
                            .header("Authorization", bearer(proprietaire)).header("Idempotency-Key", cle)
                            .contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().is4xxClientError())
                    .andExpect(header().doesNotExist("Idempotent-Replayed"));
        }
    }

    // ---------- APDP : accès et effacement

    @Test
    void leCitoyenExporteToutesSesDonnees() throws Exception {
        var export = json.readTree(mvc.perform(get("/api/v1/citoyens/me/donnees").header("Authorization", bearer(proprietaire)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("mes-donnees-malicompetences.json")))
                .andReturn().getResponse().getContentAsString());
        assertEquals("+22371000001", export.get("compte").get("telephone").asText());
        assertEquals(1, export.get("competences").size());
        assertEquals(1, export.get("preuves").size());
        assertEquals(1, export.get("validations").size());
        assertTrue(export.get("permissions").toString().contains("profile:manage_own"));
    }

    @Test
    void laSuppressionAnonymiseLeCompteEtEffaceLesFichiers() throws Exception {
        String jeton = bearer(proprietaire);
        mvc.perform(delete("/api/v1/citoyens/me").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motDePasse\":\"mauvais\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/v1/citoyens/me").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motDePasse\":\"mon-mot-de-passe\"}"))
                .andExpect(status().isNoContent());
        em.flush();
        em.clear();

        Utilisateur apres = em.find(Utilisateur.class, proprietaire.getId());
        assertFalse(apres.isActif());
        assertTrue(apres.getTelephone().startsWith("supprime-"));
        assertNull(apres.getEmail());
        Citoyen profil = em.find(Citoyen.class, proprietaire.getId());
        assertEquals("Compte", profil.getNom());
        assertFalse(Files.exists(Path.of(System.getProperty("java.io.tmpdir"), "malicompetences-test-medias", fichier)),
                "le justificatif est effacé du disque");
        // La compétence reste, anonyme, pour les statistiques ; le journal immuable aussi.
        assertNotNull(em.find(CitoyenCompetence.class, cc.getId()));

        // L'ancien jeton ne sert plus, et le numéro est de nouveau libre.
        mvc.perform(get("/api/v1/citoyens/me").header("Authorization", jeton)).andExpect(status().isUnauthorized());
        assertTrue(em.createQuery("select u from Utilisateur u where u.telephone = '+22371000001'").getResultList().isEmpty());
    }
}
