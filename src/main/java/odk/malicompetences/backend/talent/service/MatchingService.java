package odk.malicompetences.backend.talent.service;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.besoin.repository.BesoinCompetenceRepository;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.experience.repository.ExperienceRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Matching besoin ↔ talents (cahier des charges v2.0, §4.5). La base ne renvoie que les talents visibles ayant au moins
 * une compétence sous l'une des compétences demandées ; le score est ensuite calculé pour eux seuls.
 */
@Service
@Transactional(readOnly = true)
public class MatchingService {

    static final int MAX_CANDIDATS = 100;

    private final BesoinCompetenceRepository exigences;
    private final CitoyenRepository citoyens;
    private final CitoyenCompetenceRepository competences;
    private final ExperienceRepository experiences;

    public MatchingService(BesoinCompetenceRepository exigences, CitoyenRepository citoyens,
                           CitoyenCompetenceRepository competences, ExperienceRepository experiences) {
        this.exigences = exigences;
        this.citoyens = citoyens;
        this.competences = competences;
        this.experiences = experiences;
    }

    public record Candidat(Citoyen citoyen, ScoreCorrespondance.Detail detail) {
    }

    /** Talents classés par score décroissant (au plus {@value #MAX_CANDIDATS}). */
    public List<Candidat> classer(Besoin besoin) {
        List<BesoinCompetence> demandees = exigences.findByBesoinId(besoin.getId());
        if (demandees.isEmpty()) {
            return List.of();
        }
        Specification<Citoyen> uneCompetence = Specification.anyOf(demandees.stream()
                .map(e -> CriteresTalent.competence(e.getCompetence().getId(), null, null)).toList());
        return citoyens.findAll(CriteresTalent.tous(CriteresTalent.visibles(), uneCompetence), Sort.by("id")).stream()
                .map(c -> new Candidat(c, score(besoin, demandees, c)))
                .sorted(Comparator.comparingInt((Candidat c) -> c.detail().total()).reversed())
                .limit(MAX_CANDIDATS)
                .toList();
    }

    public ScoreCorrespondance.Detail score(Besoin besoin, Citoyen citoyen) {
        return score(besoin, exigences.findByBesoinId(besoin.getId()), citoyen);
    }

    private ScoreCorrespondance.Detail score(Besoin besoin, List<BesoinCompetence> demandees, Citoyen citoyen) {
        return ScoreCorrespondance.calculer(besoin, demandees, citoyen, competences.findByCitoyenId(citoyen.getId()),
                experiences.findByCitoyenId(citoyen.getId()), LocalDate.now());
    }
}
