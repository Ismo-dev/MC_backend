package odk.malicompetences.backend.institution.service;

import odk.malicompetences.backend.competence.repository.CompetenceRepository;
import odk.malicompetences.backend.competence.repository.DomeNodeRepository;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.*;
import odk.malicompetences.backend.institution.dto.InstitutionIndicateurResponse;
import odk.malicompetences.backend.institution.entity.MesureTerritoriale;
import odk.malicompetences.backend.institution.mapper.InstitutionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Espace Institution : tableau de bord, listes de choix, carte et export, au-dessus des indicateurs masqués. */
@Service
@Transactional(readOnly = true)
public class InstitutionTableauDeBordService {

    static final int TENSIONS_AFFICHEES = 5;

    private final InstitutionIndicateurService indicateurs;
    private final InstitutionFeatureGate gate;
    private final CompetenceRepository competences;
    private final DomeNodeRepository noeuds;
    private final InstitutionMapper mapper;

    public InstitutionTableauDeBordService(InstitutionIndicateurService indicateurs, InstitutionFeatureGate gate,
                                           CompetenceRepository competences, DomeNodeRepository noeuds,
                                           InstitutionMapper mapper) {
        this.indicateurs = indicateurs;
        this.gate = gate;
        this.competences = competences;
        this.noeuds = noeuds;
        this.mapper = mapper;
    }

    public List<InstitutionIndicateurResponse> skillsGap(UUID competenceId, LocalDate debut, LocalDate fin) {
        return indicateurs.lire(competenceId, debut, fin);
    }

    /** Tension = la demande dépasse l'offre (écart négatif) : les plus fortes d'abord. */
    public InstitutionDashboard tableauDeBord(UUID competenceId, LocalDate debut, LocalDate fin) {
        List<InstitutionIndicateurResponse> rows = indicateurs.lire(competenceId, debut, fin);
        long visibles = rows.stream().filter(r -> "VISIBLE".equals(r.statutConfidentialite())).count();
        List<InstitutionIndicateurResponse> tensions = rows.stream()
                .filter(r -> r.ecart() != null && r.ecart() < 0)
                .sorted(Comparator.comparing(InstitutionIndicateurResponse::ecart))
                .limit(TENSIONS_AFFICHEES)
                .toList();
        return new InstitutionDashboard(competenceId, debut, fin, visibles, rows.size() - visibles, tensions);
    }

    /** Nœuds d'un niveau DOME (1 à 5), ou toutes les compétences sans niveau. */
    public List<CompetenceOption> competences(Integer niveau) {
        gate.requireEnabled();
        if (niveau != null) {
            return noeuds.findByNiveauAndActifTrueOrderByCodeAscNomAsc(niveau).stream().map(mapper::option).toList();
        }
        return competences.findAll().stream()
                .map(mapper::optionParNom)
                .sorted(Comparator.comparing(CompetenceOption::nom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Sans historique (pas de snapshots en V1) : une seule « période », la situation du jour. */
    public List<PeriodeOption> periodes() {
        gate.requireEnabled();
        LocalDate jour = LocalDate.now();
        return List.of(new PeriodeOption(jour, jour));
    }

    public TerritoireIndicateursResponse carte(UUID competenceId, LocalDate debut, LocalDate fin, MesureTerritoriale mesure) {
        return new TerritoireIndicateursResponse(competenceId, debut, fin, mesure, indicateurs.lire(competenceId, debut, fin));
    }

    public FichierCsv export(UUID competenceId, LocalDate debut, LocalDate fin) {
        String csv = mapper.csv(indicateurs.lire(competenceId, debut, fin));
        return new FichierCsv("skills-gap-agrege.csv", csv.getBytes(StandardCharsets.UTF_8));
    }
}
