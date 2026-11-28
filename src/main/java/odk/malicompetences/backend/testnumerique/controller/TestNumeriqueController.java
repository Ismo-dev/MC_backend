package odk.malicompetences.backend.testnumerique.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.testnumerique.dto.PropositionPubliqueResponse;
import odk.malicompetences.backend.testnumerique.dto.QuestionResponse;
import odk.malicompetences.backend.testnumerique.dto.ReponsesSessionRequest;
import odk.malicompetences.backend.testnumerique.dto.ResultatTestRequest;
import odk.malicompetences.backend.testnumerique.dto.ResultatTestResponse;
import odk.malicompetences.backend.testnumerique.dto.SessionTestResponse;
import odk.malicompetences.backend.testnumerique.dto.TestNumeriqueResponse;
import odk.malicompetences.backend.testnumerique.service.PassageTestService;
import odk.malicompetences.backend.testnumerique.service.TestNumeriqueService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Tests numériques (cahier des charges v2.0, §4.3). Le candidat passe un QCM par session : il ne voit que les
 * questions tirées pour lui, dans le temps imparti. La banque complète n'est visible que de test:manage_bank.
 */
@RestController
@RequestMapping("/api/v1/tests-numeriques")
public class TestNumeriqueController {

    private final TestNumeriqueService service;
    private final PassageTestService passages;

    public TestNumeriqueController(TestNumeriqueService service, PassageTestService passages) {
        this.service = service;
        this.passages = passages;
    }

    @GetMapping("/competence/{competenceId}")
    public List<TestNumeriqueResponse> parCompetence(@PathVariable UUID competenceId) {
        return service.trouverReponsesPourCompetence(competenceId);
    }

    @GetMapping("/{id}")
    public TestNumeriqueResponse parId(@PathVariable UUID id) {
        return service.trouverReponse(id);
    }

    /** Démarre (ou reprend) un passage chronométré : questions tirées au hasard, échéance fixée. */
    @PostMapping("/{id}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('profile:manage_own')")
    public SessionTestResponse demarrer(@PathVariable UUID id) {
        return passages.demarrer(id);
    }

    /** Remise des réponses d'une session, avant l'échéance. */
    @PostMapping("/sessions/{sessionId}/reponses")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    public ResultatTestResponse repondre(@PathVariable UUID sessionId, @Valid @RequestBody ReponsesSessionRequest request) {
        return passages.remettre(sessionId, request.reponses());
    }

    /** Compatibilité : remise des réponses de la session ouverte du citoyen pour ce test. */
    @PostMapping("/{id}/resultats")
    @PreAuthorize("hasAuthority('profile:manage_own')")
    public ResultatTestResponse soumettre(@PathVariable UUID id, @Valid @RequestBody ResultatTestRequest request) {
        return passages.remettrePourTest(id, request);
    }

    /** Banque complète du test : réservée aux gestionnaires (sinon les candidats verraient toutes les questions). */
    @GetMapping("/{id}/questions")
    @PreAuthorize("hasAuthority('test:manage_bank')")
    public List<QuestionResponse> questions(@PathVariable UUID id) {
        return service.trouverQuestionsReponse(id);
    }

    @GetMapping("/questions/{questionId}/propositions")
    @PreAuthorize("hasAuthority('test:manage_bank')")
    public List<PropositionPubliqueResponse> propositions(@PathVariable UUID questionId) {
        return passages.propositions(questionId);
    }

    @GetMapping("/resultats/citoyen/{citoyenId}")
    public List<ResultatTestResponse> resultats(@PathVariable UUID citoyenId) {
        return passages.resultats(citoyenId);
    }
}
