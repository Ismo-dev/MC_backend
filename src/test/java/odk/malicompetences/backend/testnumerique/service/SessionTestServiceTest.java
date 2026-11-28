package odk.malicompetences.backend.testnumerique.service;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.testnumerique.dto.SessionTestResponse;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.ResultatTest;
import odk.malicompetences.backend.testnumerique.entity.SessionTest;
import odk.malicompetences.backend.testnumerique.entity.StatutSession;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;
import odk.malicompetences.backend.testnumerique.repository.PropositionReponseRepository;
import odk.malicompetences.backend.testnumerique.repository.QuestionRepository;
import odk.malicompetences.backend.testnumerique.repository.SessionTestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** QCM chronométrés tirés au hasard (cahier des charges v2.0, §4.3). */
class SessionTestServiceTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 11, 24, 10, 0);

    private SessionTestRepository sessions;
    private TestNumeriqueService tests;
    private QuestionRepository questions;
    private SessionTestService service;

    private final UUID citoyenId = UUID.randomUUID();
    private TestNumerique test;
    private Citoyen citoyen;
    private List<Question> banque;

    @BeforeEach
    void setUp() {
        sessions = mock(SessionTestRepository.class);
        tests = mock(TestNumeriqueService.class);
        questions = mock(QuestionRepository.class);
        CitoyenRepository citoyens = mock(CitoyenRepository.class);
        Clock horloge = Clock.fixed(MAINTENANT.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new SessionTestService(sessions, tests, questions, mock(PropositionReponseRepository.class), citoyens,
                24, 30, horloge);

        test = new TestNumerique();
        test.setId(UUID.randomUUID());
        test.setTitre("Installateur photovoltaïque");
        test.setDureeMinutes(20);
        test.setNombreQuestions(3);
        citoyen = new Citoyen();
        citoyen.setId(citoyenId);
        banque = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Question q = new Question();
            q.setId(UUID.randomUUID());
            q.setTest(test);
            q.setType(TypeQuestion.CHOIX_MULTIPLE);
            q.setOrdre(i);
            banque.add(q);
            when(questions.findById(q.getId())).thenReturn(Optional.of(q));
        }
        when(tests.trouver(test.getId())).thenReturn(test);
        when(tests.corrigeable(any())).thenReturn(true);
        when(citoyens.findById(citoyenId)).thenReturn(Optional.of(citoyen));
        when(questions.findByTestIdOrderByOrdreAsc(test.getId())).thenReturn(banque);
        when(sessions.findFirstByCitoyenIdAndTestIdAndStatutOrderByDebutDesc(any(), any(), any())).thenReturn(Optional.empty());
        when(sessions.findFirstByCitoyenIdAndTestIdAndStatutInOrderByDebutDesc(any(), any(), any())).thenReturn(Optional.empty());
        when(sessions.save(any())).thenAnswer(i -> {
            SessionTest s = i.getArgument(0);
            if (s.getId() == null) s.setId(UUID.randomUUID());
            return s;
        });
    }

    private SessionTest sessionOuverte(LocalDateTime debut) {
        SessionTest s = new SessionTest();
        s.setId(UUID.randomUUID());
        s.setTest(test);
        s.setCitoyen(citoyen);
        s.setDebut(debut);
        s.setEcheance(debut.plusMinutes(test.getDureeMinutes()));
        s.definirQuestionsTirees(banque.subList(0, 3).stream().map(Question::getId).toList());
        when(sessions.findById(s.getId())).thenReturn(Optional.of(s));
        return s;
    }

    @Test
    void leDemarrageTireLeNombreDeQuestionsPrevuEtLanceLeChronometre() {
        SessionTestResponse vue = service.demarrer(test.getId(), citoyenId);

        assertEquals(3, vue.questions().size());
        assertEquals(3, vue.questions().stream().map(SessionTestResponse.QuestionSession::id).distinct().count());
        assertTrue(vue.questions().stream().allMatch(q -> banque.stream().anyMatch(b -> b.getId().equals(q.id()))));
        assertEquals(MAINTENANT, vue.debut());
        assertEquals(MAINTENANT.plusMinutes(20), vue.echeance());
        assertEquals(StatutSession.EN_COURS, vue.statut());
    }

    @Test
    void leTirageEstAleatoire() {
        Set<List<UUID>> tirages = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            tirages.add(service.demarrer(test.getId(), citoyenId).questions().stream()
                    .map(SessionTestResponse.QuestionSession::id).toList());
        }
        assertTrue(tirages.size() > 1, "20 tirages identiques : le tirage n'est pas aléatoire");
    }

    @Test
    void sansNombreFixeToutLaBanqueEstPosee() {
        test.setNombreQuestions(null);
        assertEquals(10, service.demarrer(test.getId(), citoyenId).questions().size());
    }

    @Test
    void redemanderUneSessionOuverteRenvoieLaMeme() {
        SessionTest ouverte = sessionOuverte(MAINTENANT.minusMinutes(5));
        when(sessions.findFirstByCitoyenIdAndTestIdAndStatutOrderByDebutDesc(citoyenId, test.getId(), StatutSession.EN_COURS))
                .thenReturn(Optional.of(ouverte));

        SessionTestResponse vue = service.demarrer(test.getId(), citoyenId);

        assertEquals(ouverte.getId(), vue.id());
        verify(sessions, never()).save(any());
    }

    @Test
    void unTestNonPublieNePeutPasEtrePasse() {
        test.setActif(false);
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.demarrer(test.getId(), citoyenId));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void apresUnEchecUnDelaiSAppliqueAvantDeRetenter() {
        SessionTest echouee = sessionOuverte(MAINTENANT.minusHours(2));
        echouee.setStatut(StatutSession.SOUMISE);
        echouee.setTermineeLe(MAINTENANT.minusHours(2));
        ResultatTest resultat = new ResultatTest();
        resultat.setReussi(false);
        echouee.setResultat(resultat);
        when(sessions.findFirstByCitoyenIdAndTestIdAndStatutInOrderByDebutDesc(eq(citoyenId), eq(test.getId()), any()))
                .thenReturn(Optional.of(echouee));

        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.demarrer(test.getId(), citoyenId));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, e.getStatusCode());

        echouee.setTermineeLe(MAINTENANT.minusHours(25));
        assertDoesNotThrow(() -> service.demarrer(test.getId(), citoyenId));
    }

    @Test
    void lesReponsesApresLEcheanceSontRefuseesEtLaSessionExpire() {
        SessionTest s = sessionOuverte(MAINTENANT.minusMinutes(21));   // échéance dépassée de 1 min (> marge 30 s)

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.soumettre(s.getId(), citoyenId, Map.of()));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertEquals(StatutSession.EXPIREE, s.getStatut());
        verify(tests, never()).corriger(any(), any(), any(), any());
    }

    @Test
    void uneRemiseDansLaMargeDeTransmissionEstAcceptee() {
        SessionTest s = sessionOuverte(MAINTENANT.minusMinutes(20).minusSeconds(20)); // 20 s après l'échéance
        when(tests.corriger(any(), any(), any(), any())).thenReturn(new ResultatTest());
        assertDoesNotThrow(() -> service.soumettre(s.getId(), citoyenId, Map.of()));
        assertEquals(StatutSession.SOUMISE, s.getStatut());
    }

    @SuppressWarnings("unchecked")
    @Test
    void laCorrectionNePorteQueSurLesQuestionsTirees() {
        SessionTest s = sessionOuverte(MAINTENANT.minusMinutes(5));
        ResultatTest resultat = new ResultatTest();
        when(tests.corriger(any(), any(), any(), any())).thenReturn(resultat);

        service.soumettre(s.getId(), citoyenId, Map.of());

        ArgumentCaptor<List<Question>> corrigees = ArgumentCaptor.forClass(List.class);
        verify(tests).corriger(eq(test), eq(citoyenId), corrigees.capture(), any());
        assertEquals(s.questionsTirees(), corrigees.getValue().stream().map(Question::getId).toList());
        assertEquals(StatutSession.SOUMISE, s.getStatut());
        assertSame(resultat, s.getResultat());
    }

    @Test
    void uneSessionDejaRemiseNePeutPasEtreRemiseDeNouveau() {
        SessionTest s = sessionOuverte(MAINTENANT.minusMinutes(5));
        s.setStatut(StatutSession.SOUMISE);
        assertThrows(ResponseStatusException.class, () -> service.soumettre(s.getId(), citoyenId, Map.of()));
    }

    @Test
    void laSessionDUnAutreCitoyenEstIntrouvable() {
        SessionTest s = sessionOuverte(MAINTENANT.minusMinutes(5));
        assertThrows(odk.malicompetences.backend.common.exception.ResourceNotFoundException.class,
                () -> service.soumettre(s.getId(), UUID.randomUUID(), Map.of()));
    }

    @Test
    void siLaBanqueAChangePendantLePassageLaTentativeEstAnnulee() {
        SessionTest s = sessionOuverte(MAINTENANT.minusMinutes(5));
        when(questions.findById(s.questionsTirees().get(1))).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.soumettre(s.getId(), citoyenId, Map.of()));

        assertEquals(StatutSession.ANNULEE, s.getStatut());
        verify(tests, never()).corriger(any(), any(), any(), any());
    }
}
