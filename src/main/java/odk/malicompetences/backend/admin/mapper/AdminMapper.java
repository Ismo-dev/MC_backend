package odk.malicompetences.backend.admin.mapper;

import odk.malicompetences.backend.admin.dto.*;
import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.organisation.dto.OrganisationResponse;
import odk.malicompetences.backend.testnumerique.entity.PropositionReponse;
import odk.malicompetences.backend.testnumerique.entity.Question;
import odk.malicompetences.backend.testnumerique.entity.TestNumerique;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.validation.dto.ValidationResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/** Conversions des écrans d'administration (entités et réponses métier vers les DTO d'administration). */
@Component
public class AdminMapper {

    public CitoyenAdminResponse citoyen(Citoyen c) {
        return new CitoyenAdminResponse(c.getId(), c.getNom(), c.getPrenom(),
                c.getDisponibilite() == null ? null : c.getDisponibilite().name());
    }

    public OrganisationAdminResponse organisation(OrganisationResponse o) {
        return new OrganisationAdminResponse(
                o.id(), o.utilisateurId(), o.utilisateurEmail(), o.nom(), o.description(),
                o.statut() == null ? null : o.statut().name(), o.motifStatut(),
                o.typeOrganisation() == null ? null : o.typeOrganisation().name(), o.typeOrganisationLibelle(),
                o.numeroRccm(), o.nif(), o.communeNom(), o.regionNom(),
                o.nombreDocuments(), o.documentsManquants().size(), o.dossierComplet());
    }

    public ValidationAdminResponse validation(ValidationResponse v) {
        return new ValidationAdminResponse(v.id(), v.type().name(), "Compétence " + v.citoyenCompetenceId(), v.statut().name());
    }

    public CentreAdminResponse centre(Centre centre, long competencesAgreees) {
        Utilisateur admin = centre.getAdministrateur();
        return new CentreAdminResponse(
                centre.getId(), centre.getNom(), centre.getDescription(), centre.getAdresse(), centre.getTelephone(),
                admin == null ? null : admin.getId(),
                admin == null ? null : (admin.getEmail() != null ? admin.getEmail() : admin.getTelephone()),
                centre.getStatut(), competencesAgreees);
    }

    public CompetenceAdminResponse competence(Competence c) {
        return new CompetenceAdminResponse(c.getId(), c.getNom(), c.getDescription(), c.getMetier().getNom(),
                c.getBrancheActivite() == null ? null : c.getBrancheActivite().getNom());
    }

    public AdminUserResponse utilisateur(Utilisateur u, Role roleAffiche) {
        return new AdminUserResponse(u.getId(), u.getEmail(), u.getTelephone(), roleAffiche.name(), u.isActif(),
                u.getDateCreation());
    }

    /**
     * @param questions    questions du test, dans l'ordre
     * @param propositions propositions d'une question
     */
    public TestAdminResponse test(TestNumerique test, List<Question> questions,
                                  Function<Question, List<PropositionReponse>> propositions) {
        List<QuestionAdminResponse> q = questions.stream()
                .map(question -> new QuestionAdminResponse(question.getId(), question.getTexte(),
                        question.getType().name(), question.getOrdre(),
                        propositions.apply(question).stream()
                                .map(p -> new PropositionAdminResponse(p.getId(), p.getTexte(), p.isCorrecte()))
                                .toList()))
                .toList();
        return new TestAdminResponse(test.getId(), test.getCompetence().getId(), test.getTitre(), test.getDescription(),
                test.isActif() ? "PUBLIQUE" : "BROUILLON", q, test.getDureeMinutes(), test.getNombreQuestions());
    }

    public Question question(QuestionAdminRequest r, TestNumerique test) {
        Question q = new Question();
        q.setTest(test);
        q.setTexte(r.texte());
        q.setType(r.type());
        q.setOrdre(r.ordre());
        return q;
    }

    public PropositionReponse proposition(PropositionAdminRequest r, Question question) {
        PropositionReponse p = new PropositionReponse();
        p.setQuestion(question);
        p.setTexte(r.texte());
        p.setCorrecte(r.correcte());
        return p;
    }
}
