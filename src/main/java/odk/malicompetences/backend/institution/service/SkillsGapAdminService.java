package odk.malicompetences.backend.institution.service;

import odk.malicompetences.backend.institution.dto.InstitutionDtos.SkillsGapCalcule;
import odk.malicompetences.backend.institution.mapper.InstitutionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Skills-gap de l'administration : offre, demande et écart calculés à la demande. Vue interne, non masquée
 * (l'espace Institution et le portail public appliquent, eux, le seuil de confidentialité).
 */
@Service
@Transactional(readOnly = true)
public class SkillsGapAdminService {

    private final IndicateurCalculService calcul;
    private final InstitutionMapper mapper;

    public SkillsGapAdminService(IndicateurCalculService calcul, InstitutionMapper mapper) {
        this.calcul = calcul;
        this.mapper = mapper;
    }

    /**
     * @param niveau  1 branche, 2 famille, 3 sous-famille, 4 métier ; null = par compétence déclarée
     * @param noeudId restreint à un nœud du niveau choisi
     */
    public SkillsGapCalcule calculer(Integer niveau, UUID noeudId) {
        var resultat = calcul.calculer(niveau, noeudId);
        return new SkillsGapCalcule(resultat.calculeLe(), IndicateurCalculService.CRITERES,
                IndicateurCalculService.LIMITES, resultat.lignes().stream().map(mapper::ligne).toList());
    }
}
