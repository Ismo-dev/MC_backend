package odk.malicompetences.backend.institution.service;

import odk.malicompetences.backend.institution.dto.InstitutionIndicateurResponse;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.StatistiquePublique;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.StatistiquesPubliques;

import odk.malicompetences.backend.common.regle.MasquageStatistique;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.repository.DomeNodeRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;
import odk.malicompetences.backend.territoire.repository.TerritoireRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Statistiques publiques par territoire, calculées à la demande (IndicateurCalculService) puis protégées :
 * une cellule de 1 à 4 personnes distinctes est masquée, ainsi qu'une cellule complémentaire pour
 * empêcher la déduction par différence. Aucun identifiant ni effectif brut n'est renvoyé.
 *
 * <p>Le nœud interrogé peut être de n'importe quel niveau DOME (v2.0 §4.6) : une branche, une famille ou une
 * sous-famille agrège toutes les compétences situées dessous (citoyens dédoublonnés).
 */
@Service
@Transactional(readOnly = true)
public class InstitutionIndicateurService {
    static final int SEUIL_MINIMAL = MasquageStatistique.SEUIL_PAR_DEFAUT;

    private final IndicateurCalculService calcul;
    private final TerritoireRepository regionRepository;
    private final DomeNodeRepository noeuds;
    private final InstitutionFeatureGate gate;

    public InstitutionIndicateurService(
            IndicateurCalculService calcul,
            TerritoireRepository regionRepository,
            DomeNodeRepository noeuds,
            InstitutionFeatureGate gate
    ) {
        this.calcul = calcul;
        this.regionRepository = regionRepository;
        this.noeuds = noeuds;
        this.gate = gate;
    }

    /** Les dates sont facultatives : le calcul porte sur la situation au jour de la demande. */
    public List<InstitutionIndicateurResponse> lire(UUID competenceId, LocalDate debut, LocalDate fin) {
        gate.requireEnabled();
        if (competenceId == null) {
            throw new IllegalArgumentException("La compétence (nœud DOME) est obligatoire.");
        }
        DomeNode competence = noeuds.findById(competenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Nœud DOME introuvable."));
        LocalDate jour = LocalDate.now();
        IndicateurCalculService.Calcul resultat = calcul.calculer(competence.niveauDome(), competenceId);

        Map<UUID, IndicateurCalculService.Ligne> parTerritoire = new HashMap<>();
        for (var l : resultat.lignes()) {
            if (l.territoire() != null) parTerritoire.put(l.territoire().getId(), l);
        }
        List<Territoire> territoires = regionRepository.findAllByNiveauNot(NiveauTerritoire.CERCLE).stream()
                .filter(r -> r.getCodeStable() != null && !r.getCodeStable().isBlank())
                .sorted(Comparator.comparing(Territoire::getCodeStable))
                .toList();

        // Règle de confidentialité isolée dans MasquageStatistique (effectif = personnes distinctes, ici l'offre).
        Map<UUID, Integer> effectifs = new LinkedHashMap<>();
        for (Territoire r : territoires) effectifs.put(r.getId(), offre(parTerritoire.get(r.getId())));
        Set<UUID> masques = MasquageStatistique.cellulesMasquees(effectifs, SEUIL_MINIMAL);

        List<InstitutionIndicateurResponse> output = new ArrayList<>();
        for (Territoire r : territoires) {
            var l = parTerritoire.get(r.getId());
            boolean masque = masques.contains(r.getId());
            int offre = offre(l);
            int demande = l == null ? 0 : l.demande();
            output.add(new InstitutionIndicateurResponse(
                    r.getCodeStable(), r.getNom(), competence.getId(), competence.getNom(),
                    debut == null ? jour : debut, fin == null ? jour : fin,
                    masque ? null : offre,
                    masque ? null : demande,
                    masque ? null : offre - demande,
                    masque ? "MASQUE" : "VISIBLE",
                    masque ? "effectif trop faible ou suppression complémentaire" : null,
                    resultat.calculeLe()));
        }
        return List.copyOf(output);
    }

    /** Niveaux DOME publiables : branche (1), famille (2), sous-famille (3). */
    public static final int NIVEAU_PUBLIC_MAX = 3;

    /** Une ligne de la statistique publique nationale ; offre, demande et écart sont nuls si la cellule est masquée. */
    /**
     * Statistiques macro du portail public (v2.0 §1 et §4.6) : situation nationale des nœuds DOME d'un niveau 1 à 3
     * (éventuellement sous un parent), cellules de 1 à 4 personnes masquées avec suppression complémentaire.
     */
    public StatistiquesPubliques statistiquesPubliques(int niveau, UUID parentId) {
        gate.requireEnabled();
        if (niveau < 1 || niveau > NIVEAU_PUBLIC_MAX) {
            throw new IllegalArgumentException("Statistiques publiques : niveau DOME 1, 2 ou 3.");
        }
        IndicateurCalculService.Calcul resultat = calcul.calculer(niveau, null);
        List<IndicateurCalculService.Ligne> nationales = resultat.lignes().stream()
                .filter(l -> l.territoire() == null)
                .filter(l -> parentId == null || (l.noeud().getParent() != null && parentId.equals(l.noeud().getParent().getId())))
                .sorted(Comparator.comparing((IndicateurCalculService.Ligne l) -> l.noeud().getCode() == null ? "~" : l.noeud().getCode())
                        .thenComparing(l -> l.noeud().getNom(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        Map<UUID, Integer> effectifs = new LinkedHashMap<>();
        nationales.forEach(l -> effectifs.put(l.noeud().getId(), l.offre()));
        Set<UUID> masques = MasquageStatistique.cellulesMasquees(effectifs, SEUIL_MINIMAL);
        List<StatistiquePublique> lignes = nationales.stream().map(l -> {
            boolean m = masques.contains(l.noeud().getId());
            return new StatistiquePublique(l.noeud().getId(), l.noeud().getCode(), l.noeud().getNom(), niveau,
                    m ? null : l.offre(), m ? null : l.demande(), m ? null : l.ecart(), m ? "MASQUE" : "VISIBLE");
        }).toList();
        return new StatistiquesPubliques(resultat.calculeLe(), niveau, parentId, SEUIL_MINIMAL,
                IndicateurCalculService.CRITERES, IndicateurCalculService.LIMITES, lignes);
    }

    private static int offre(IndicateurCalculService.Ligne l) {
        return l == null ? 0 : l.offre();
    }
}
