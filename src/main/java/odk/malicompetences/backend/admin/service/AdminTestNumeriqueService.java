package odk.malicompetences.backend.admin.service;

import odk.malicompetences.backend.admin.dto.PropositionAdminRequest;
import odk.malicompetences.backend.admin.dto.QuestionAdminRequest;
import odk.malicompetences.backend.admin.dto.TestAdminRequest;
import odk.malicompetences.backend.admin.dto.TestAdminResponse;
import odk.malicompetences.backend.admin.mapper.AdminMapper;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.repository.CompetenceRepository;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;
import odk.malicompetences.backend.testnumerique.repository.PropositionReponseRepository;
import odk.malicompetences.backend.testnumerique.repository.QuestionRepository;
import odk.malicompetences.backend.testnumerique.repository.TestNumeriqueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Banque de tests numériques (QCM à réponses multiples) gérée par l'administration. */
@Service
@Transactional
public class AdminTestNumeriqueService {

    private final TestNumeriqueRepository tests;
    private final QuestionRepository questions;
    private final PropositionReponseRepository propositions;
    private final CompetenceRepository competences;
    private final AdminMapper mapper;

    public AdminTestNumeriqueService(TestNumeriqueRepository tests, QuestionRepository questions,
                                     PropositionReponseRepository propositions, CompetenceRepository competences,
                                     AdminMapper mapper) {
        this.tests = tests;
        this.questions = questions;
        this.propositions = propositions;
        this.competences = competences;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<TestAdminResponse> lister() {
        return tests.findAll().stream().map(this::reponse).toList();
    }

    public TestAdminResponse creer(TestAdminRequest request) {
        if (request.competenceId() == null || request.titre() == null || request.titre().isBlank()) {
            throw new IllegalArgumentException("Une compétence et un titre sont obligatoires.");
        }
        validerQuestionsQcm(request.questions());
        TestNumerique test = new TestNumerique();
        test.setCompetence(competence(request.competenceId()));
        test.setTitre(request.titre());
        test.setDescription(request.description());
        test.setActif(Boolean.TRUE.equals(request.actif()));
        if (request.dureeMinutes() != null) test.setDureeMinutes(request.dureeMinutes());
        test.setNombreQuestions(request.nombreQuestions());
        TestNumerique saved = tests.save(test);
        remplacerQuestions(saved, request.questions());
        return reponse(saved);
    }

    public TestAdminResponse modifier(UUID id, TestAdminRequest request) {
        TestNumerique test = test(id);
        if (request.questions() != null) validerQuestionsQcm(request.questions());
        if (request.competenceId() != null) test.setCompetence(competence(request.competenceId()));
        if (request.titre() != null) test.setTitre(request.titre());
        if (request.description() != null) test.setDescription(request.description());
        if (request.actif() != null) test.setActif(request.actif());
        if (request.dureeMinutes() != null) test.setDureeMinutes(request.dureeMinutes());
        if (request.nombreQuestions() != null) test.setNombreQuestions(request.nombreQuestions());
        test = tests.save(test);
        if (request.questions() != null) remplacerQuestions(test, request.questions());
        return reponse(test);
    }

    public void archiver(UUID id) {
        TestNumerique test = test(id);
        test.setActif(false);
        tests.save(test);
    }

    private TestNumerique test(UUID id) {
        return tests.findById(id).orElseThrow(() -> new IllegalArgumentException("Test numérique introuvable."));
    }

    private Competence competence(UUID id) {
        return competences.findById(id).orElseThrow(() -> new IllegalArgumentException("Compétence introuvable."));
    }

    private TestAdminResponse reponse(TestNumerique test) {
        return mapper.test(test, questions.findByTestIdOrderByOrdreAsc(test.getId()),
                q -> propositions.findByQuestionId(q.getId()));
    }

    private void remplacerQuestions(TestNumerique test, List<QuestionAdminRequest> nouvelles) {
        List<Question> anciennes = questions.findByTestIdOrderByOrdreAsc(test.getId());
        for (Question q : anciennes) {
            propositions.deleteAll(propositions.findByQuestionId(q.getId()));
        }
        questions.deleteAll(anciennes);
        for (QuestionAdminRequest r : nouvelles) {
            Question q = questions.save(mapper.question(r, test));
            if (r.propositions() != null) {
                propositions.saveAll(r.propositions().stream().map(p -> mapper.proposition(p, q)).toList());
            }
        }
    }

    static void validerQuestionsQcm(List<QuestionAdminRequest> liste) {
        if (liste == null || liste.isEmpty()) {
            throw new IllegalArgumentException("Ajoutez au moins une question à choix multiples.");
        }
        for (QuestionAdminRequest question : liste) {
            if (question == null || question.type() != TypeQuestion.CHOIX_MULTIPLE) {
                throw new IllegalArgumentException("Les tests numériques acceptent uniquement les QCM à réponses multiples.");
            }
            if (question.propositions() == null || question.propositions().size() < 2) {
                throw new IllegalArgumentException("Chaque question doit proposer au moins deux réponses.");
            }
            if (question.propositions().stream().anyMatch(p -> p == null || p.texte() == null || p.texte().isBlank())) {
                throw new IllegalArgumentException("Les propositions ne peuvent pas être vides.");
            }
            if (question.propositions().stream().noneMatch(PropositionAdminRequest::correcte)) {
                throw new IllegalArgumentException("Chaque question doit avoir au moins une réponse correcte.");
            }
        }
    }
}
