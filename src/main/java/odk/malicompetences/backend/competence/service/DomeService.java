package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.competence.mapper.DomeMapper;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.dto.DomeDtos.NoeudDome;
import odk.malicompetences.backend.competence.dto.DomeDtos.NoeudDomeRequest;
import odk.malicompetences.backend.competence.entity.*;
import odk.malicompetences.backend.competence.repository.DomeNodeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Référentiel DOME à 5 niveaux (cahier des charges v2.0, §2.1). Règle de structure : un nœud de niveau N a pour
 * parent un nœud de niveau N-1 (niveau 1 : aucun parent). Les nœuds déclarables sont aux niveaux 4 et 5.
 */
@Service
@Transactional
public class DomeService {

    static final int MIN_RECHERCHE = 2;
    static final int MAX_RESULTATS = 20;

    private final DomeNodeRepository noeuds;

    public DomeService(DomeNodeRepository noeuds) {
        this.noeuds = noeuds;
    }

    @Transactional(readOnly = true)
    public List<NoeudDome> enfants(UUID parentId) {
        if (parentId != null) {
            noeud(parentId);
        }
        return noeuds.enfants(parentId).stream().map(DomeMapper::noeudDome).toList();
    }

    @Transactional(readOnly = true)
    public NoeudDome lire(UUID id) {
        return DomeMapper.noeudDome(noeud(id));
    }

    /** Autocomplétion (par défaut aux niveaux 4 et 5, ceux que l'on déclare). */
    @Transactional(readOnly = true)
    public List<NoeudDome> rechercher(String q, Set<Integer> niveaux) {
        if (q == null || q.trim().length() < MIN_RECHERCHE) {
            throw new IllegalArgumentException("Saisissez au moins " + MIN_RECHERCHE + " caractères.");
        }
        Set<Integer> cibles = niveaux == null || niveaux.isEmpty() ? Set.of(4, 5) : niveaux;
        return noeuds.rechercher(q.trim(), cibles, PageRequest.of(0, MAX_RESULTATS)).stream().map(DomeMapper::noeudDome).toList();
    }

    public NoeudDome creer(NoeudDomeRequest r) {
        DomeNode n = instancier(r.niveau());
        n.setParent(parentValide(r.niveau(), r.parentId()));
        remplir(n, r);
        verifierCode(n);
        return DomeMapper.noeudDome(noeuds.save(n));
    }

    public NoeudDome modifier(UUID id, NoeudDomeRequest r) {
        DomeNode n = noeud(id);
        if (r.niveau() != n.niveauDome()) {
            throw new IllegalArgumentException("Le niveau d'un nœud ne change pas : créez-en un nouveau.");
        }
        n.setParent(parentValide(n.niveauDome(), r.parentId()));
        remplir(n, r);
        verifierCode(n);
        return DomeMapper.noeudDome(noeuds.save(n));
    }

    /** Suppression d'un nœud sans enfant (l'utilisation par des profils, besoins ou tests est contrôlée par la base). */
    public void supprimer(UUID id) {
        DomeNode n = noeud(id);
        if (noeuds.existsByParentId(id)) {
            throw new IllegalStateException("Ce nœud a des sous-niveaux : supprimez-les ou désactivez-le.");
        }
        noeuds.delete(n);
        noeuds.flush();
    }

    // ---------- Écrans hérités secteur / métier (décision D1) : secteur = branche (niveau 1) ; un métier créé par
    // ces écrans reçoit une famille (niveau 2) et une sous-famille (niveau 3) provisoires portant son nom.

    public BrancheActivite creerSecteurProvisoire(String nom, String description) {
        BrancheActivite b = new BrancheActivite();
        b.setNom(nom);
        b.setDescription(description);
        return noeuds.save(b);
    }

    public Metier creerMetierProvisoire(BrancheActivite branche, String nom, String description) {
        FamilleProfessionnelle f = new FamilleProfessionnelle();
        f.setParent(branche);
        f.setNom(nom);
        f.setDescription(description);
        f = noeuds.save(f);
        SousFamilleProfessionnelle sf = new SousFamilleProfessionnelle();
        sf.setParent(f);
        sf.setNom(nom);
        sf.setDescription(description);
        sf = noeuds.save(sf);
        Metier m = new Metier();
        m.setParent(sf);
        m.setNom(nom);
        m.setDescription(description);
        return noeuds.save(m);
    }

    /** Rattache un métier à une autre branche : sa famille (niveau 2) change de parent. */
    public void deplacerMetierProvisoire(Metier metier, BrancheActivite branche) {
        SousFamilleProfessionnelle sf = metier.getSousFamille();
        FamilleProfessionnelle f = sf == null ? null : sf.getFamille();
        if (f != null && (f.getParent() == null || !f.getParent().getId().equals(branche.getId()))) {
            f.setParent(branche);
            noeuds.save(f);
        }
    }

    /**
     * Supprime un nœud puis, en remontant, chaque parent intermédiaire (niveaux 2 et 3) resté sans enfant. Une branche
     * (niveau 1) n'est jamais supprimée d'office.
     */
    public void supprimerAvecParentVide(DomeNode n) {
        DomeNode parent = n.getParent() == null ? null : (DomeNode) org.hibernate.Hibernate.unproxy(n.getParent());
        noeuds.delete(n);
        noeuds.flush();
        while (parent != null && parent.niveauDome() > 1 && !noeuds.existsByParentId(parent.getId())) {
            DomeNode suivant = parent.getParent() == null ? null
                    : (DomeNode) org.hibernate.Hibernate.unproxy(parent.getParent());
            noeuds.delete(parent);
            noeuds.flush();
            parent = suivant;
        }
    }

    // ----------

    /** Forme du code (2/4/6/8 chiffres, préfixe du parent) et unicité. */
    private void verifierCode(DomeNode n) {
        CodeDome.verifier(n.niveauDome(), n.getCode(), n.getParent() == null ? null : n.getParent().getCode());
        if (n.getCode() != null) {
            noeuds.findByCode(n.getCode()).filter(autre -> !autre.getId().equals(n.getId())).ifPresent(autre -> {
                throw new IllegalStateException("Le code DOME « " + n.getCode() + " » est déjà attribué à « "
                        + autre.getNom() + " ».");
            });
        }
    }

    private DomeNode noeud(UUID id) {
        return noeuds.findById(id).orElseThrow(() -> new ResourceNotFoundException("Nœud DOME introuvable."));
    }

    private DomeNode parentValide(int niveau, UUID parentId) {
        if (niveau == 1) {
            if (parentId != null) throw new IllegalArgumentException("Une branche d'activités (niveau 1) n'a pas de parent.");
            return null;
        }
        if (parentId == null) {
            throw new IllegalArgumentException("Un nœud de niveau " + niveau + " doit avoir un parent de niveau " + (niveau - 1) + ".");
        }
        DomeNode parent = noeud(parentId);
        if (parent.niveauDome() != niveau - 1) {
            throw new IllegalArgumentException("Le parent d'un nœud de niveau " + niveau + " doit être de niveau " + (niveau - 1)
                    + " (il est de niveau " + parent.niveauDome() + ").");
        }
        return parent;
    }

    static DomeNode instancier(int niveau) {
        return switch (niveau) {
            case 1 -> new BrancheActivite();
            case 2 -> new FamilleProfessionnelle();
            case 3 -> new SousFamilleProfessionnelle();
            case 4 -> new Metier();
            case 5 -> new CompetenceOperationnelle();
            default -> throw new IllegalArgumentException("Le niveau DOME va de 1 à 5.");
        };
    }

    private static void remplir(DomeNode n, NoeudDomeRequest r) {
        n.setNom(r.nom().trim());
        n.setCode(r.code() == null || r.code().isBlank() ? null : r.code().trim());
        n.setDescription(r.description());
        if (n instanceof Competence c) {
            c.setParcoursAutorises(r.parcoursPossibles());
        }
    }
}
