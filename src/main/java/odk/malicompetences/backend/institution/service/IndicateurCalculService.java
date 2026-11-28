package odk.malicompetences.backend.institution.service;

import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.besoin.repository.BesoinCompetenceRepository;
import odk.malicompetences.backend.besoin.entity.StatutBesoin;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Indicateurs offre / demande / écart calculés À LA DEMANDE (consignes V1.2 : pas de snapshots en V1).
 * <ul>
 *   <li><b>Offre</b> = nombre de citoyens DISTINCTS ayant la compétence VALIDEE et encore valable
 *       (valide_jusqu_au vide ou non dépassé), rattachés au territoire par leur commune de référence.</li>
 *   <li><b>Demande</b> = somme des personnes recherchées (quantité, 1 par défaut) dans les besoins
 *       OUVERTS et non expirés (date de fin vide ou non dépassée).</li>
 *   <li><b>Écart</b> = offre − demande (négatif : pénurie).</li>
 *   <li><b>Zones qui se chevauchent</b> : un besoin est compté UNE fois, dans sa zone la plus précise
 *       (commune → sa région ; sinon cercle → sa région ; sinon région ou district) ; sans zone, il n'est
 *       compté qu'au niveau national. Un citoyen sans commune n'est compté qu'au niveau national.</li>
 *   <li>Les totaux par compétence ne s'additionnent pas pour compter des personnes uniques.</li>
 *   <li><b>Agrégation DOME</b> (v2.0 §4.6) : avec un niveau 1 à 5, chaque compétence est rattachée à son ancêtre de ce
 *       niveau (branche, famille, sous-famille, métier). Un citoyen qui a plusieurs compétences validées sous le
 *       même nœud n'y est compté qu'une fois.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class IndicateurCalculService {

    private final CitoyenCompetenceRepository citoyenCompetences;
    private final BesoinCompetenceRepository besoinCompetences;

    public IndicateurCalculService(CitoyenCompetenceRepository citoyenCompetences,
                                   BesoinCompetenceRepository besoinCompetences) {
        this.citoyenCompetences = citoyenCompetences;
        this.besoinCompetences = besoinCompetences;
    }

    /** Une cellule : nœud DOME × territoire (territoire nul = niveau national). */
    public record Ligne(DomeNode noeud, Territoire territoire, int offre, int demande) {
        public int ecart() {
            return offre - demande;
        }
    }

    public record Calcul(LocalDateTime calculeLe, List<Ligne> lignes) {
    }

    public static final String CRITERES = "Offre : citoyens distincts ayant la compétence validée et encore valable. "
            + "Demande : personnes recherchées dans les besoins ouverts et non expirés. Écart = offre − demande.";
    public static final String LIMITES = "Un besoin sans zone et un citoyen sans commune ne sont comptés qu'au niveau national. "
            + "Une compétence non renseignée n'est pas une compétence absente ; l'absence de diplôme n'est pas l'absence de savoir-faire.";

    /** Par compétence déclarée (sans agrégation). */
    public Calcul calculer(UUID competenceId) {
        return calculer(null, competenceId);
    }

    /**
     * @param niveau  niveau DOME d'agrégation (1 à 5) ; null = chaque compétence telle quelle
     * @param noeudId ne garder que ce nœud (du niveau d'agrégation) ; null = tous
     */
    public Calcul calculer(Integer niveau, UUID noeudId) {
        if (niveau != null && (niveau < 1 || niveau > 5)) {
            throw new IllegalArgumentException("Le niveau DOME va de 1 à 5.");
        }
        LocalDate jour = LocalDate.now();
        return new Calcul(LocalDateTime.now(), agreger(
                citoyenCompetences.findByEtat(EtatCompetence.VALIDEE),
                besoinCompetences.findByBesoin_Statut(StatutBesoin.OUVERT),
                jour, niveau, noeudId));
    }

    static List<Ligne> agreger(List<CitoyenCompetence> validees, List<BesoinCompetence> demandes,
                               LocalDate jour, UUID competenceId) {
        return agreger(validees, demandes, jour, null, competenceId);
    }

    /** Nœud de rattachement d'une compétence au niveau demandé (null : la compétence n'a pas d'ancêtre à ce niveau). */
    private static DomeNode rattachement(Competence c, Integer niveau) {
        return niveau == null ? c : c.ancetre(niveau);
    }

    /** Cœur du calcul, sans accès à la base (testable). */
    static List<Ligne> agreger(List<CitoyenCompetence> validees, List<BesoinCompetence> demandes,
                               LocalDate jour, Integer niveau, UUID noeudId) {
        Map<UUID, DomeNode> competences = new LinkedHashMap<>();
        Map<UUID, Territoire> territoires = new HashMap<>();
        // clé : competenceId|territoireId (territoire vide = national)
        Map<String, Set<UUID>> offre = new HashMap<>();
        Map<String, Integer> demande = new HashMap<>();

        for (CitoyenCompetence cc : validees) {
            DomeNode c = cc.getCompetence() == null ? null : rattachement(cc.getCompetence(), niveau);
            if (c == null || (noeudId != null && !noeudId.equals(c.getId()))) continue;
            if (cc.getEtat() != EtatCompetence.VALIDEE) continue;
            if (cc.getValideJusquau() != null && cc.getValideJusquau().isBefore(jour)) continue;
            competences.put(c.getId(), c);
            UUID personne = cc.getCitoyen().getId();
            offre.computeIfAbsent(cle(c, null), k -> new HashSet<>()).add(personne);
            Territoire r = cc.getCitoyen().getCommune() == null ? null : territoireRegional(cc.getCitoyen().getCommune().getRegion());
            if (r != null) {
                territoires.put(r.getId(), r);
                offre.computeIfAbsent(cle(c, r), k -> new HashSet<>()).add(personne);
            }
        }
        for (BesoinCompetence bc : demandes) {
            DomeNode c = bc.getCompetence() == null ? null : rattachement(bc.getCompetence(), niveau);
            if (c == null || (noeudId != null && !noeudId.equals(c.getId()))) continue;
            var besoin = bc.getBesoin();
            if (besoin == null || besoin.getStatut() != StatutBesoin.OUVERT) continue;
            if (besoin.getDateFin() != null && besoin.getDateFin().isBefore(jour)) continue;
            int quantite = bc.getQuantite() == null || bc.getQuantite() < 1 ? 1 : bc.getQuantite();
            competences.put(c.getId(), c);
            demande.merge(cle(c, null), quantite, Integer::sum);
            Territoire r = zone(besoin);
            if (r != null) {
                territoires.put(r.getId(), r);
                demande.merge(cle(c, r), quantite, Integer::sum);
            }
        }

        List<Ligne> lignes = new ArrayList<>();
        for (DomeNode c : competences.values()) {
            lignes.add(new Ligne(c, null, taille(offre.get(cle(c, null))), demande.getOrDefault(cle(c, null), 0)));
            for (Territoire r : territoires.values()) {
                String k = cle(c, r);
                if (offre.containsKey(k) || demande.containsKey(k)) {
                    lignes.add(new Ligne(c, r, taille(offre.get(k)), demande.getOrDefault(k, 0)));
                }
            }
        }
        lignes.sort(Comparator.comparing((Ligne l) -> l.noeud().getNom(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(l -> l.territoire() == null ? "" : l.territoire().getNom()));
        return lignes;
    }

    /** Zone la plus précise d'un besoin, ramenée à sa région (ou au district). */
    static Territoire zone(odk.malicompetences.backend.besoin.entity.Besoin besoin) {
        if (besoin.getCommune() != null) return territoireRegional(besoin.getCommune().getRegion());
        return territoireRegional(besoin.getRegion());
    }

    /** Un cercle est ramené à sa région ; une région ou le district restent inchangés. */
    public static Territoire territoireRegional(Territoire r) {
        if (r == null) return null;
        if (r.getNiveau() == NiveauTerritoire.CERCLE) return r.getParent();
        return r;
    }

    private static String cle(DomeNode c, Territoire r) {
        return c.getId() + "|" + (r == null ? "" : r.getId());
    }

    private static int taille(Set<UUID> s) {
        return s == null ? 0 : s.size();
    }
}
