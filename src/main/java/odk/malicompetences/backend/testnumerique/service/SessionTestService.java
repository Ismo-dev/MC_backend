package odk.malicompetences.backend.testnumerique.service;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.testnumerique.dto.PropositionPubliqueResponse;
import odk.malicompetences.backend.testnumerique.dto.SessionTestResponse;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.ResultatTest;
import odk.malicompetences.backend.testnumerique.entity.SessionTest;
import odk.malicompetences.backend.testnumerique.entity.StatutSession;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.testnumerique.repository.PropositionReponseRepository;
import odk.malicompetences.backend.testnumerique.repository.QuestionRepository;
import odk.malicompetences.backend.testnumerique.repository.SessionTestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Moteur de tests numériques (cahier des charges v2.0, §4.3) : QCM chronométrés, questions tirées au hasard
 * dans la banque du test, correction sécurisée côté serveur sur les seules questions tirées.
 * <ul>
 *   <li>Une seule session ouverte par test et par citoyen ; la redemander renvoie la même (connexion instable).</li>
 *   <li>Réponses refusées après l'échéance (+ marge de transmission) : la session expire et compte comme un échec.</li>
 *   <li>Après un échec, un délai s'applique avant une nouvelle tentative.</li>
 * </ul>
 */
@Service
@Transactional
public class SessionTestService {

    private static final SecureRandom HASARD = new SecureRandom();
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final SessionTestRepository sessions;
    private final TestNumeriqueService tests;
    private final QuestionRepository questions;
    private final PropositionReponseRepository propositions;
    private final CitoyenRepository citoyens;
    private final long delaiHeures;
    private final long margeSecondes;
    private final Clock horloge;
    private odk.malicompetences.backend.testnumerique.mapper.TestNumeriqueMapper mapper =
            new odk.malicompetences.backend.testnumerique.mapper.TestNumeriqueMapper();

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setMapper(odk.malicompetences.backend.testnumerique.mapper.TestNumeriqueMapper mapper) {
        this.mapper = mapper;
    }

    @Autowired
    public SessionTestService(SessionTestRepository sessions, TestNumeriqueService tests, QuestionRepository questions,
                              PropositionReponseRepository propositions, CitoyenRepository citoyens,
                              @Value("${app.tests.delai-nouvelle-tentative-heures:24}") long delaiHeures,
                              @Value("${app.tests.marge-transmission-secondes:30}") long margeSecondes) {
        this(sessions, tests, questions, propositions, citoyens, delaiHeures, margeSecondes, Clock.systemDefaultZone());
    }

    SessionTestService(SessionTestRepository sessions, TestNumeriqueService tests, QuestionRepository questions,
                       PropositionReponseRepository propositions, CitoyenRepository citoyens,
                       long delaiHeures, long margeSecondes, Clock horloge) {
        this.sessions = sessions;
        this.tests = tests;
        this.questions = questions;
        this.propositions = propositions;
        this.citoyens = citoyens;
        this.delaiHeures = delaiHeures;
        this.margeSecondes = margeSecondes;
        this.horloge = horloge;
    }

    /** Démarre (ou reprend) le passage d'un test : tirage des questions et lancement du chronomètre. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public SessionTestResponse demarrer(UUID testId, UUID citoyenId) {
        TestNumerique test = tests.trouver(testId);
        if (!test.isActif()) {
            throw conflit("Ce test n'est pas publié.");
        }
        tests.competenceDeclaree(test, citoyenId);
        Citoyen citoyen = citoyens.findById(citoyenId)
                .orElseThrow(() -> new ResourceNotFoundException("Citoyen introuvable"));
        LocalDateTime maintenant = LocalDateTime.now(horloge);

        Optional<SessionTest> ouverte = sessions.findFirstByCitoyenIdAndTestIdAndStatutOrderByDebutDesc(
                citoyenId, testId, StatutSession.EN_COURS);
        if (ouverte.isPresent()) {
            SessionTest session = ouverte.get();
            if (!depassee(session, maintenant)) {
                return vue(session);
            }
            terminer(session, StatutSession.EXPIREE, session.getEcheance());
        }
        verifierDelai(citoyenId, testId, maintenant);

        List<UUID> banque = new ArrayList<>(questions.findByTestIdOrderByOrdreAsc(testId).stream()
                .filter(tests::corrigeable).map(Question::getId).toList());
        if (banque.isEmpty()) {
            throw conflit("Ce test n'a pas encore de questions.");
        }
        Collections.shuffle(banque, HASARD);
        int nombre = test.getNombreQuestions() == null ? banque.size() : Math.min(test.getNombreQuestions(), banque.size());

        SessionTest session = new SessionTest();
        session.setTest(test);
        session.setCitoyen(citoyen);
        session.definirQuestionsTirees(banque.subList(0, nombre));
        session.setDebut(maintenant);
        session.setEcheance(maintenant.plusMinutes(test.getDureeMinutes()));
        return vue(sessions.save(session));
    }

    /** Remise des réponses d'une session ; correction côté serveur sur les questions tirées. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public ResultatTest soumettre(UUID sessionId, UUID citoyenId, Map<UUID, List<UUID>> reponses) {
        SessionTest session = sessions.findById(sessionId)
                .filter(s -> s.getCitoyen().getId().equals(citoyenId))
                .orElseThrow(() -> new ResourceNotFoundException("Session de test introuvable"));
        return remettre(session, reponses);
    }

    /** Compatibilité : remise pour un test, rattachée à la session ouverte du citoyen. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public ResultatTest soumettrePourTest(UUID testId, UUID citoyenId, Map<UUID, List<UUID>> reponses) {
        SessionTest session = sessions.findFirstByCitoyenIdAndTestIdAndStatutOrderByDebutDesc(
                        citoyenId, testId, StatutSession.EN_COURS)
                .orElseThrow(() -> conflit("Démarrez d'abord le test : POST /api/v1/tests-numeriques/" + testId + "/sessions"));
        return remettre(session, reponses);
    }

    private ResultatTest remettre(SessionTest session, Map<UUID, List<UUID>> reponses) {
        if (session.getStatut() != StatutSession.EN_COURS) {
            throw conflit("Cette session est terminée.");
        }
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        if (depassee(session, maintenant)) {
            terminer(session, StatutSession.EXPIREE, maintenant);
            throw conflit("Temps écoulé : les réponses devaient être remises avant le "
                    + session.getEcheance().format(FORMAT) + ".");
        }
        List<Question> tirees = new ArrayList<>();
        for (UUID id : session.questionsTirees()) {
            Optional<Question> question = questions.findById(id);
            if (question.isEmpty()) {
                terminer(session, StatutSession.ANNULEE, maintenant);
                throw conflit("Ce test a été modifié pendant votre passage : la tentative est annulée, recommencez.");
            }
            tirees.add(question.get());
        }
        ResultatTest resultat = tests.corriger(session.getTest(), session.getCitoyen().getId(), tirees, reponses);
        session.setResultat(resultat);
        terminer(session, StatutSession.SOUMISE, maintenant);
        return resultat;
    }

    /** Après un échec (score insuffisant ou temps écoulé), un délai s'applique avant de retenter. */
    private void verifierDelai(UUID citoyenId, UUID testId, LocalDateTime maintenant) {
        sessions.findFirstByCitoyenIdAndTestIdAndStatutInOrderByDebutDesc(citoyenId, testId,
                        EnumSet.of(StatutSession.SOUMISE, StatutSession.EXPIREE))
                .filter(derniere -> derniere.getStatut() == StatutSession.EXPIREE
                        || derniere.getResultat() == null || !Boolean.TRUE.equals(derniere.getResultat().getReussi()))
                .map(derniere -> derniere.getTermineeLe().plusHours(delaiHeures))
                .filter(possibleLe -> possibleLe.isAfter(maintenant))
                .ifPresent(possibleLe -> {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                            "Nouvelle tentative possible à partir du " + possibleLe.format(FORMAT) + ".");
                });
    }

    private boolean depassee(SessionTest session, LocalDateTime maintenant) {
        return maintenant.isAfter(session.getEcheance().plusSeconds(margeSecondes));
    }

    private void terminer(SessionTest session, StatutSession statut, LocalDateTime le) {
        session.setStatut(statut);
        session.setTermineeLe(le);
        sessions.save(session);
    }

    private SessionTestResponse vue(SessionTest session) {
        List<SessionTestResponse.QuestionSession> vues = new ArrayList<>();
        for (UUID id : session.questionsTirees()) {
            questions.findById(id).ifPresent(q -> vues.add(new SessionTestResponse.QuestionSession(
                    q.getId(), q.getTexte(), q.getType(),
                    propositions.findByQuestionId(q.getId()).stream().map(mapper::propositionPublique).toList())));
        }
        TestNumerique test = session.getTest();
        return new SessionTestResponse(session.getId(), test.getId(), test.getTitre(), session.getStatut(),
                session.getDebut(), session.getEcheance(), test.getDureeMinutes(), vues);
    }

    private static ResponseStatusException conflit(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
