package odk.malicompetences.backend.talent.service;

import jakarta.persistence.criteria.*;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.entity.Disponibilite;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Critères de recherche de talents exécutés EN BASE (cahier des charges v2.0, §4.4) : chaque critère est une
 * {@link Specification} combinable ; la base filtre et pagine, au lieu de charger tous les citoyens.
 */
public final class CriteresTalent {

    private CriteresTalent() {
    }

    /** Profil visible : compte actif, profil complet (sexe, photo, localisation), au moins une compétence engagée. */
    public static Specification<Citoyen> visibles() {
        return (root, query, cb) -> {
            Join<Object, Object> compte = root.join("utilisateur");
            Subquery<UUID> engagee = query.subquery(UUID.class);
            Root<CitoyenCompetence> cc = engagee.from(CitoyenCompetence.class);
            engagee.select(cc.get("id")).where(cb.equal(cc.get("citoyen"), root),
                    cb.notEqual(cc.get("etat"), EtatCompetence.NON_VERIFIEE));
            return cb.and(cb.isTrue(compte.get("actif")), cb.isNotNull(root.get("sexe")),
                    cb.isNotNull(root.get("photoUrl")), cb.notEqual(root.get("photoUrl"), ""),
                    cb.or(cb.isNotNull(root.get("commune")),
                            cb.and(diaspora(root, cb), cb.isNotNull(root.get("territoireIntervention")))),
                    cb.exists(engagee));
        };
    }

    /**
     * Au moins une compétence déclarée sous ce nœud DOME (à n'importe quel niveau 1 à 5 : le nœud lui-même ou un
     * ancêtre), au niveau minimum et dans l'un des états demandés ; chaque paramètre est facultatif.
     */
    public static Specification<Citoyen> competence(UUID noeudId, NiveauCompetence niveauMin, Collection<EtatCompetence> etats) {
        if (noeudId == null && niveauMin == null && (etats == null || etats.isEmpty())) {
            return null;
        }
        return (root, query, cb) -> {
            Subquery<UUID> sq = query.subquery(UUID.class);
            Root<CitoyenCompetence> cc = sq.from(CitoyenCompetence.class);
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(cc.get("citoyen"), root));
            if (noeudId != null) {
                Join<Object, Object> c = cc.join("competence");
                Join<Object, Object> p1 = c.join("parent", JoinType.LEFT);
                Join<Object, Object> p2 = p1.join("parent", JoinType.LEFT);
                Join<Object, Object> p3 = p2.join("parent", JoinType.LEFT);
                Join<Object, Object> p4 = p3.join("parent", JoinType.LEFT);
                p.add(cb.or(cb.equal(c.get("id"), noeudId), cb.equal(p1.get("id"), noeudId), cb.equal(p2.get("id"), noeudId),
                        cb.equal(p3.get("id"), noeudId), cb.equal(p4.get("id"), noeudId)));
            }
            if (niveauMin != null) {
                p.add(cc.get("niveau").in(Arrays.stream(NiveauCompetence.values())
                        .filter(n -> n.ordinal() >= niveauMin.ordinal()).toList()));
            }
            if (etats != null && !etats.isEmpty()) {
                p.add(cc.get("etat").in(etats));
            }
            sq.select(cc.get("id")).where(p.toArray(Predicate[]::new));
            return cb.exists(sq);
        };
    }

    /** Territoire à n'importe quel niveau (région, District, cercle) ; pour la diaspora, la région d'intervention. */
    public static Specification<Citoyen> territoire(UUID territoireId) {
        if (territoireId == null) return null;
        return (root, query, cb) -> {
            Join<Object, Object> commune = root.join("commune", JoinType.LEFT);
            Join<Object, Object> intervention = root.join("territoireIntervention", JoinType.LEFT);
            return cb.or(cb.equal(commune.get("region").get("id"), territoireId),
                    cb.equal(commune.get("cercle").get("id"), territoireId),
                    cb.equal(intervention.get("id"), territoireId));
        };
    }

    public static Specification<Citoyen> commune(UUID communeId) {
        return communeId == null ? null : (root, query, cb) -> cb.equal(root.get("commune").get("id"), communeId);
    }

    public static Specification<Citoyen> quartier(UUID quartierId) {
        return quartierId == null ? null : (root, query, cb) -> cb.equal(root.get("quartierVillage").get("id"), quartierId);
    }

    public static Specification<Citoyen> disponibilite(String saisie) {
        if (saisie == null || saisie.isBlank()) return null;
        Disponibilite d;
        try {
            d = Disponibilite.valueOf(saisie.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Disponibilité inconnue : « " + saisie + " ».");
        }
        return (root, query, cb) -> cb.equal(root.get("disponibilite"), d);
    }

    /** true : diaspora seulement ; false : résidents du Mali seulement. */
    public static Specification<Citoyen> diaspora(Boolean diaspora) {
        if (diaspora == null) return null;
        return (root, query, cb) -> diaspora ? diaspora(root, cb) : cb.not(diaspora(root, cb));
    }

    /** Texte libre sur le nom d'une compétence déclarée (ou de son métier) et/ou la commune et la région. */
    public static Specification<Citoyen> texte(String saisie, boolean competences, boolean lieux) {
        if (saisie == null || saisie.isBlank()) return null;
        String motif = "%" + saisie.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> {
            List<Predicate> ou = new ArrayList<>();
            if (competences) {
                Subquery<UUID> sq = query.subquery(UUID.class);
                Root<CitoyenCompetence> cc = sq.from(CitoyenCompetence.class);
                Join<Object, Object> c = cc.join("competence");
                Join<Object, Object> p1 = c.join("parent", JoinType.LEFT);
                sq.select(cc.get("id")).where(cb.equal(cc.get("citoyen"), root),
                        cb.or(cb.like(cb.lower(c.get("nom")), motif), cb.like(cb.lower(p1.get("nom")), motif)));
                ou.add(cb.exists(sq));
            }
            if (lieux) {
                Join<Object, Object> commune = root.join("commune", JoinType.LEFT);
                Join<Object, Object> region = commune.join("region", JoinType.LEFT);
                ou.add(cb.like(cb.lower(commune.get("nom")), motif));
                ou.add(cb.like(cb.lower(region.get("nom")), motif));
            }
            return cb.or(ou.toArray(Predicate[]::new));
        };
    }

    private static Predicate diaspora(Root<Citoyen> root, CriteriaBuilder cb) {
        return cb.and(cb.isNotNull(root.get("paysResidence")), cb.notEqual(root.get("paysResidence"), "ML"));
    }

    /** Combine les critères renseignés (un critère null = filtre non demandé). */
    @SafeVarargs
    public static Specification<Citoyen> tous(Specification<Citoyen>... criteres) {
        return Specification.allOf(java.util.Arrays.stream(criteres).filter(java.util.Objects::nonNull).toList());
    }
}
