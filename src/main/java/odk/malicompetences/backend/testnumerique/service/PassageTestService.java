package odk.malicompetences.backend.testnumerique.service;

import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.testnumerique.dto.PropositionPubliqueResponse;
import odk.malicompetences.backend.testnumerique.dto.ResultatTestRequest;
import odk.malicompetences.backend.testnumerique.dto.ResultatTestResponse;
import odk.malicompetences.backend.testnumerique.dto.SessionTestResponse;
import odk.malicompetences.backend.testnumerique.mapper.TestNumeriqueMapper;
import odk.malicompetences.backend.testnumerique.repository.ResultatTestRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Passage d'un test numérique par le citoyen connecté, et consultation des résultats. */
@Service
@Transactional
public class PassageTestService {

    private final SessionTestService sessions;
    private final TestNumeriqueService tests;
    private final ResultatTestRepository resultats;
    private final TestNumeriqueMapper mapper;

    public PassageTestService(SessionTestService sessions, TestNumeriqueService tests, ResultatTestRepository resultats,
                              TestNumeriqueMapper mapper) {
        this.sessions = sessions;
        this.tests = tests;
        this.resultats = resultats;
        this.mapper = mapper;
    }

    /** Démarre (ou reprend) un passage chronométré : questions tirées au hasard, échéance fixée. */
    public SessionTestResponse demarrer(UUID testId) {
        return sessions.demarrer(testId, moi());
    }

    /** Remise des réponses d'une session, avant l'échéance. */
    public ResultatTestResponse remettre(UUID sessionId, Map<UUID, List<UUID>> reponses) {
        return mapper.resultat(sessions.soumettre(sessionId, moi(), reponses));
    }

    /** Compatibilité : remise des réponses de la session ouverte du citoyen pour ce test. */
    public ResultatTestResponse remettrePourTest(UUID testId, ResultatTestRequest request) {
        UUID moi = moi();
        if (!moi.equals(request.citoyenId())) {
            throw new AccessDeniedException("Vous ne pouvez soumettre un test que pour votre propre compte.");
        }
        return mapper.resultat(sessions.soumettrePourTest(testId, moi, request.reponses()));
    }

    @Transactional(readOnly = true)
    public List<PropositionPubliqueResponse> propositions(UUID questionId) {
        return tests.trouverPropositions(questionId).stream().map(mapper::propositionPublique).toList();
    }

    /** Résultats d'un citoyen : lui-même ou l'administration. */
    @Transactional(readOnly = true)
    public List<ResultatTestResponse> resultats(UUID citoyenId) {
        boolean lui = Acces.utilisateurId().map(citoyenId::equals).orElse(false);
        if (!Acces.estAdministrateur() && !lui) {
            throw new AccessDeniedException("Vous ne pouvez consulter que vos propres résultats.");
        }
        return resultats.findByCitoyenIdOrderByDatePassageDesc(citoyenId).stream().map(mapper::resultat).toList();
    }

    private static UUID moi() {
        return Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identité de session invalide."));
    }
}
