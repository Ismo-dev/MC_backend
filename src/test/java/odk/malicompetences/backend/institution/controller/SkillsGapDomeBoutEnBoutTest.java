package odk.malicompetences.backend.institution.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.besoin.entity.StatutBesoin;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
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
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Skills-Gap agrégé aux niveaux DOME et statistiques publiques masquées (cahier des charges v2.0, §1 et §4.6). */
@SpringBootTest(properties = {"app.institution.enabled=true", "app.institution.confidentiality-reviewed=true"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SkillsGapDomeBoutEnBoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();

    private Utilisateur admin;
    private BrancheActivite numerique, energie, transports;
    private Metier developpeur;
    private int numero = 500;

    private <T extends DomeNode> T noeud(T n, String code, String nom, DomeNode parent) {
        n.setCode(code);
        n.setNom(nom);
        n.setParent(parent);
        em.persist(n);
        return n;
    }

    /** Une branche > famille > sous-famille > métier > compétences, codes dérivés de celui de la branche. */
    private CompetenceOperationnelle[] arbre(BrancheActivite b, String nomMetier, int competences) {
        String c = b.getCode();
        Metier m = noeud(new Metier(), c + "010101", nomMetier,
                noeud(new SousFamilleProfessionnelle(), c + "0101", "SF " + nomMetier,
                        noeud(new FamilleProfessionnelle(), c + "01", "F " + nomMetier, b)));
        if (b == numerique) developpeur = m;
        CompetenceOperationnelle[] r = new CompetenceOperationnelle[competences];
        for (int i = 0; i < competences; i++) {
            r[i] = noeud(new CompetenceOperationnelle(), m.getCode() + "-0" + (i + 1), nomMetier + " " + i, m);
        }
        return r;
    }

    private Utilisateur compte(Role role) {
        Utilisateur u = new Utilisateur();
        u.setTelephone("+2237300" + (numero++));
        u.setPasswordHash("x");
        u.setRole(role);
        em.persist(u);
        return u;
    }

    private void valides(int personnes, CompetenceOperationnelle... competences) {
        for (int i = 0; i < personnes; i++) {
            Citoyen c = new Citoyen();
            c.setUtilisateur(compte(Role.CITOYEN));
            c.setNom("N" + numero);
            c.setPrenom("P");
            c.setCodePasseport("MC-2026-S" + numero);
            em.persist(c);
            for (CompetenceOperationnelle co : competences) {
                CitoyenCompetence cc = new CitoyenCompetence();
                cc.setCitoyen(c);
                cc.setCompetence(co);
                cc.setNiveau(NiveauCompetence.EXPERT);
                cc.setEtat(EtatCompetence.VALIDEE);
                cc.setDateDeclaration(LocalDateTime.now());
                em.persist(cc);
            }
        }
    }

    @BeforeEach
    void preparer() {
        numerique = noeud(new BrancheActivite(), "15", "INFORMATION ET COMMUNICATION", null);
        energie = noeud(new BrancheActivite(), "06", "ÉLECTRICITÉ ET GAZ", null);
        transports = noeud(new BrancheActivite(), "12", "TRANSPORTS", null);
        CompetenceOperationnelle[] dev = arbre(numerique, "Développeur", 2);
        CompetenceOperationnelle[] elec = arbre(energie, "Électricien", 1);
        CompetenceOperationnelle[] chauffeur = arbre(transports, "Chauffeur", 1);
        valides(4, dev[0], dev[1]);   // 4 personnes, 2 compétences chacune : 4 et non 8 au niveau branche
        valides(2, dev[0]);
        valides(2, elec[0]);
        valides(9, chauffeur[0]);

        admin = compte(Role.ADMIN);
        Utilisateur o = compte(Role.ORGANISATION);
        Organisation org = new Organisation();
        org.setUtilisateur(o);
        org.setNom("Tech SA");
        org.setStatut(StatutOrganisation.APPROUVEE);
        em.persist(org);
        Besoin b = new Besoin();
        b.setOrganisation(org);
        b.setTitre("Développeurs");
        b.setStatut(StatutBesoin.OUVERT);
        b.setDateCreation(LocalDateTime.now());
        em.persist(b);
        BesoinCompetence bc = new BesoinCompetence();
        bc.setBesoin(b);
        bc.setCompetence(dev[1]);
        bc.setNiveauMinimum(NiveauCompetence.INTERMEDIAIRE);
        bc.setQuantite(10);
        em.persist(bc);
        em.flush();
    }

    private JsonNode lire(String url, Utilisateur qui) throws Exception {
        var requete = get(url);
        if (qui != null) requete.header("Authorization", "Bearer " + jwt.generateToken(qui));
        return json.readTree(mvc.perform(requete).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private static Map<String, JsonNode> parNom(JsonNode lignes, String champ) {
        Map<String, JsonNode> m = new HashMap<>();
        lignes.forEach(l -> m.put(l.get(champ).asText(), l));
        return m;
    }

    @Test
    void leSkillsGapSAgregeAuxNiveauxDomeEnDedoublonnantLesCitoyens() throws Exception {
        var branches = parNom(lire("/api/v1/indicateurs/skills-gap?niveau=1", admin).get("lignes"), "competenceNom");
        JsonNode info = branches.get("INFORMATION ET COMMUNICATION");
        assertEquals(6, info.get("offre").asInt(), "6 personnes distinctes, pas 10 compétences");
        assertEquals(10, info.get("demande").asInt());
        assertEquals(-4, info.get("ecart").asInt());
        assertEquals(1, info.get("niveauDome").asInt());
        assertEquals("15", info.get("codeDome").asText());

        JsonNode metier = lire("/api/v1/indicateurs/skills-gap?niveau=4&noeudId=" + developpeur.getId(), admin).get("lignes");
        assertEquals(1, metier.size());
        assertEquals(6, metier.get(0).get("offre").asInt(), "les compétences de niveau 5 remontent au métier");

        assertEquals(3, lire("/api/v1/indicateurs/skills-gap?niveau=3", admin).get("lignes").size());
        mvc.perform(get("/api/v1/indicateurs/skills-gap?niveau=1")).andExpect(status().isUnauthorized());
    }

    @Test
    void lesStatistiquesPubliquesSontLibresEtMasqueesSousCinqPersonnes() throws Exception {
        JsonNode stats = lire("/api/v1/public/statistiques/skills-gap?niveau=1", null);
        assertEquals(5, stats.get("seuil").asInt());
        var lignes = parNom(stats.get("lignes"), "nom");
        assertEquals(3, lignes.size());
        // Énergie (2 personnes) masquée ; Information (6) masquée en complément, sinon déductible du total.
        assertEquals("MASQUE", lignes.get("ÉLECTRICITÉ ET GAZ").get("statutConfidentialite").asText());
        assertTrue(lignes.get("ÉLECTRICITÉ ET GAZ").get("offre").isNull());
        assertEquals("MASQUE", lignes.get("INFORMATION ET COMMUNICATION").get("statutConfidentialite").asText());
        assertEquals("VISIBLE", lignes.get("TRANSPORTS").get("statutConfidentialite").asText());
        assertEquals(9, lignes.get("TRANSPORTS").get("offre").asInt());
        assertEquals("06", stats.get("lignes").get(0).get("code").asText(), "ordre des codes DOME");

        // Filtre par parent : les familles d'une branche.
        JsonNode familles = lire("/api/v1/public/statistiques/skills-gap?niveau=2&parentId=" + transports.getId(), null).get("lignes");
        assertEquals(1, familles.size());
        assertEquals("1201", familles.get(0).get("code").asText());

        // Niveaux 4 et 5 : trop fins pour le public.
        mvc.perform(get("/api/v1/public/statistiques/skills-gap?niveau=4")).andExpect(status().isBadRequest());
        assertFalse(stats.toString().contains("+22373"), "aucune donnée personnelle");
    }
}
