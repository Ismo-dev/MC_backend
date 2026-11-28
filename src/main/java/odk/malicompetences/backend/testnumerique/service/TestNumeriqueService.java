package odk.malicompetences.backend.testnumerique.service;

import odk.malicompetences.backend.testnumerique.mapper.TestNumeriqueMapper;

import odk.malicompetences.backend.competence.entity.EtatCompetence;

import odk.malicompetences.backend.validation.entity.ActionJournal;

import odk.malicompetences.backend.validation.service.JournalValidationService;

import odk.malicompetences.backend.competence.service.CycleCompetence;

import odk.malicompetences.backend.testnumerique.entity.PropositionReponse;
import odk.malicompetences.backend.testnumerique.repository.PropositionReponseRepository;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.repository.QuestionRepository;
import odk.malicompetences.backend.testnumerique.dto.QuestionResponse;
import odk.malicompetences.backend.testnumerique.entity.ResultatTest;
import odk.malicompetences.backend.testnumerique.repository.ResultatTestRepository;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.testnumerique.repository.TestNumeriqueRepository;
import odk.malicompetences.backend.testnumerique.dto.TestNumeriqueResponse;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.repository.PreuveRepository;
import odk.malicompetences.backend.preuve.entity.TypePreuve;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class TestNumeriqueService {

    private final JournalValidationService journal;

    private final TestNumeriqueRepository testRepository;
    private final QuestionRepository questionRepository;
    private final PropositionReponseRepository propositionRepository;
    private final ResultatTestRepository resultatRepository;
    private final CitoyenRepository citoyenRepository;
    private final CitoyenCompetenceRepository citoyenCompetenceRepository;
    private final PreuveRepository preuveRepository;
    private final odk.malicompetences.backend.parcours.service.ReglesModaliteService reglesModalite;

    public TestNumeriqueService(TestNumeriqueRepository testRepository,
                                QuestionRepository questionRepository,
                                PropositionReponseRepository propositionRepository,
                                ResultatTestRepository resultatRepository,
                                CitoyenRepository citoyenRepository,
                                CitoyenCompetenceRepository citoyenCompetenceRepository,
                                PreuveRepository preuveRepository,
                                odk.malicompetences.backend.parcours.service.ReglesModaliteService reglesModalite,
                                JournalValidationService journal) {
        this.journal = journal;
        this.testRepository = testRepository;
        this.questionRepository = questionRepository;
        this.propositionRepository = propositionRepository;
        this.resultatRepository = resultatRepository;
        this.citoyenRepository = citoyenRepository;
        this.citoyenCompetenceRepository = citoyenCompetenceRepository;
        this.preuveRepository = preuveRepository;
        this.reglesModalite = reglesModalite;
    }

    @Transactional(readOnly = true)
    public TestNumerique trouver(UUID id) {
        return testRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Test numérique introuvable"));
    }

    @Transactional(readOnly = true)
    public List<TestNumerique> trouverPourCompetence(UUID competenceId) {
        return testRepository.findByCompetenceIdAndActifTrue(competenceId);
    }

    @Transactional(readOnly = true)
    public List<Question> trouverQuestions(UUID testId) {
        trouver(testId);
        return questionRepository.findByTestIdOrderByOrdreAsc(testId);
    }

    @Transactional(readOnly = true)
    public TestNumeriqueResponse trouverReponse(UUID id) {
        return TestNumeriqueMapper.testNumeriqueResponse(trouver(id));
    }

    @Transactional(readOnly = true)
    public List<TestNumeriqueResponse> trouverReponsesPourCompetence(UUID competenceId) {
        return testRepository.findByCompetenceIdAndActifTrue(competenceId).stream()
                .map(TestNumeriqueMapper::testNumeriqueResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> trouverQuestionsReponse(UUID testId) {
        return trouverQuestions(testId).stream().map(TestNumeriqueMapper::questionResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PropositionReponse> trouverPropositions(UUID questionId) {
        return propositionRepository.findByQuestionId(questionId);
    }

    /** Compétence déclarée par le citoyen pour ce test (préalable obligatoire au passage). */
    public CitoyenCompetence competenceDeclaree(TestNumerique test, UUID citoyenId) {
        return citoyenCompetenceRepository
                .findByCitoyenIdAndCompetenceId(citoyenId, test.getCompetence().getId())
                .orElseThrow(() -> new IllegalStateException("Le citoyen doit d'abord déclarer cette compétence"));
    }

    /** Une question est corrigeable automatiquement si elle a des propositions et n'est pas à texte libre. */
    public boolean corrigeable(Question question) {
        return question.getType() != TypeQuestion.TEXTE_LIBRE
                && !propositionRepository.findByQuestionId(question.getId()).isEmpty();
    }

    /**
     * Correction côté serveur, sur les SEULES questions tirées pour la session (cahier des charges v2.0, §4.3).
     * Au-dessus du seuil : preuve TEST_NUMERIQUE et badge « Compétence Testée » sans intervention humaine.
     */
    public ResultatTest corriger(TestNumerique test, UUID citoyenId, List<Question> questions,
                                 Map<UUID, List<UUID>> reponses) {
        Citoyen citoyen = citoyenRepository.findById(citoyenId)
                .orElseThrow(() -> new ResourceNotFoundException("Citoyen introuvable"));
        CitoyenCompetence competence = competenceDeclaree(test, citoyenId);
        Map<UUID, List<UUID>> donneesParQuestion = reponses == null ? Map.of() : reponses;

        int scored = 0;
        int correct = 0;

        for (Question question : questions) {
            List<PropositionReponse> propositions = propositionRepository.findByQuestionId(question.getId());
            if (question.getType() == TypeQuestion.TEXTE_LIBRE || propositions.isEmpty()) {
                continue;
            }
            scored++;
            Set<UUID> attendues = propositions.stream().filter(PropositionReponse::isCorrecte)
                    .map(PropositionReponse::getId).collect(java.util.stream.Collectors.toSet());
            Set<UUID> donnees = new HashSet<>(donneesParQuestion.getOrDefault(question.getId(), List.of()));
            if (attendues.equals(donnees)) {
                correct++;
            }
        }

        BigDecimal score = scored == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(correct * 100.0 / scored).setScale(2, RoundingMode.HALF_UP);
        // Seuil de réussite fixé par les règles de la compétence (60 % par défaut).
        int seuil = reglesModalite.seuilReussiteTest(test.getCompetence().getId());
        boolean reussi = score.compareTo(BigDecimal.valueOf(seuil)) >= 0;

        // Seul un test réussi (60 % ou plus) devient une preuve jointe à la compétence du citoyen.
        Preuve preuve = null;
        if (reussi) {
            preuve = new Preuve();
            preuve.setCitoyenCompetence(competence);
            preuve.setType(TypePreuve.TEST_NUMERIQUE);
            preuve.setTitre("Test réussi : " + test.getTitre());
            preuve.setDescription("Score obtenu : " + score + " %");
            preuve.setDateDepot(LocalDateTime.now());
            preuve = preuveRepository.save(preuve);
            // Badge « Compétence Testée » attribué automatiquement, sans intervention humaine.
            EtatCompetence avant = competence.getEtat();
            if (CycleCompetence.testReussi(competence)) {
                citoyenCompetenceRepository.save(competence);
            }
            journal.tracerSysteme(competence, avant, ActionJournal.TEST_REUSSI, "TEST_NUMERIQUE",
                    "Test « " + test.getTitre() + " » réussi : " + score + " % (seuil " + seuil + " %)");
        }

        ResultatTest resultat = new ResultatTest();
        resultat.setTest(test);
        resultat.setCitoyen(citoyen);
        resultat.setScore(score);
        resultat.setReussi(reussi);
        resultat.setDatePassage(LocalDateTime.now());
        resultat.setPreuve(preuve);
        return resultatRepository.save(resultat);
    }
}
