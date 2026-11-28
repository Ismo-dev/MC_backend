package odk.malicompetences.backend.testnumerique.mapper;

import java.util.UUID;
import odk.malicompetences.backend.testnumerique.dto.QuestionResponse;
import odk.malicompetences.backend.testnumerique.dto.TestNumeriqueResponse;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.testnumerique.entity.TypeQuestion;

import odk.malicompetences.backend.testnumerique.dto.PropositionPubliqueResponse;
import odk.malicompetences.backend.testnumerique.dto.ResultatTestResponse;
import odk.malicompetences.backend.testnumerique.entity.PropositionReponse;
import odk.malicompetences.backend.testnumerique.entity.ResultatTest;
import org.springframework.stereotype.Component;

@Component
public class TestNumeriqueMapper {

    public ResultatTestResponse resultat(ResultatTest r) {
        return new ResultatTestResponse(r.getId(), r.getTest().getId(), r.getCitoyen().getId(),
                r.getScore(), Boolean.TRUE.equals(r.getReussi()), r.getDatePassage(),
                r.getPreuve() != null ? r.getPreuve().getId() : null);
    }

    /** Vue candidat : jamais l'indication « correcte ». */
    public PropositionPubliqueResponse propositionPublique(PropositionReponse p) {
        return new PropositionPubliqueResponse(p.getId(), p.getTexte());
    }

    public static QuestionResponse questionResponse(Question question) {
        return new QuestionResponse(question.getId(), question.getTexte(), question.getType(), question.getOrdre());
    }

    /** À appeler pendant la transaction : lit le nom de la compétence. */
    public static TestNumeriqueResponse testNumeriqueResponse(TestNumerique test) {
        return new TestNumeriqueResponse(
                test.getId(),
                test.getCompetence().getId(),
                test.getCompetence().getNom(),
                test.getTitre(),
                test.getDescription(),
                test.isActif(),
                test.getDureeMinutes(),
                test.getNombreQuestions());
    }
}
