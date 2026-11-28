package odk.malicompetences.backend.validation.service;

import static org.mockito.ArgumentMatchers.isNull;

import static org.mockito.ArgumentMatchers.eq;

import odk.malicompetences.backend.validation.entity.ActionJournal;

import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.preuve.repository.PreuveRepository;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.validation.dto.ValidationRequest;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;
import odk.malicompetences.backend.validation.mapper.ValidationMapper;
import odk.malicompetences.backend.validation.repository.ValidationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static odk.malicompetences.backend.competence.entity.EtatCompetence.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Branchement du cycle de vie (§4.2) dans les demandes et décisions de validation. */
class ValidationCycleCompetenceTest {

    private ValidationRepository validations;
    private CitoyenCompetenceRepository competences;
    private UtilisateurRepository utilisateurs;
    private JournalValidationService journal;
    private ValidationService service;
    private CitoyenCompetence cc;

    @BeforeEach
    void setUp() {
        validations = mock(ValidationRepository.class);
        competences = mock(CitoyenCompetenceRepository.class);
        utilisateurs = mock(UtilisateurRepository.class);
        ValidationMapper mapper = spy(new ValidationMapper());
        doReturn(null).when(mapper).toResponse(any());
        journal = mock(JournalValidationService.class);
        service = new ValidationService(validations, competences, mock(PreuveRepository.class), utilisateurs,
                mock(CentreRepository.class), mapper, journal);

        cc = new CitoyenCompetence();
        cc.setId(UUID.randomUUID());
        cc.setEtat(NON_VERIFIEE);
        when(competences.findById(cc.getId())).thenReturn(Optional.of(cc));
        when(validations.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private Validation demandeEnAttente() {
        Validation v = new Validation();
        v.setId(UUID.randomUUID());
        v.setCitoyenCompetence(cc);
        v.setStatut(StatutValidation.EN_ATTENTE);
        when(validations.findById(v.getId())).thenReturn(Optional.of(v));
        return v;
    }

    @Test
    void uneDemandeDEvaluationPasseLaCompetenceEnCours() {
        Utilisateur evaluateur = new Utilisateur();
        evaluateur.setId(UUID.randomUUID());
        when(utilisateurs.findById(evaluateur.getId())).thenReturn(Optional.of(evaluateur));

        service.creerValidation(new ValidationRequest(cc.getId(), null, null, TypeValidation.VALIDATION_PRATIQUE, null, null),
                evaluateur.getId().toString());

        assertEquals(EN_COURS, cc.getEtat());
        verify(competences).save(cc);
        verify(journal).tracer(eq(cc), eq(NON_VERIFIEE), eq(ActionJournal.EVALUATION_DEMANDEE),
                eq("VALIDATION_PRATIQUE"), isNull(), any());
    }

    @Test
    void uneDecisionFavorableValideLaCompetence() {
        cc.setEtat(EN_COURS);
        service.decider(demandeEnAttente().getId(), StatutValidation.APPROUVEE, null, null, null);
        assertEquals(VALIDEE, cc.getEtat());
        assertNotNull(cc.getValideeLe());
        verify(journal).tracer(eq(cc), eq(EN_COURS), eq(ActionJournal.VALIDATION), any(), isNull(), any());
    }

    @Test
    void unRejetSansAutreDemandeRejetteLaCompetence() {
        cc.setEtat(EN_COURS);
        when(validations.existsByCitoyenCompetenceIdAndStatut(cc.getId(), StatutValidation.EN_ATTENTE)).thenReturn(false);

        service.decider(demandeEnAttente().getId(), StatutValidation.REJETEE, "Preuve illisible", null, null);

        assertEquals(REJETEE, cc.getEtat());
        // Le rejet est tracé avec son motif.
        verify(journal).tracer(eq(cc), eq(EN_COURS), eq(ActionJournal.REJET), any(), eq("Preuve illisible"), any());
    }

    @Test
    void unRejetAlorsQuUneAutreDemandeEstEnAttenteLaisseLaCompetenceEnCours() {
        cc.setEtat(EN_COURS);
        when(validations.existsByCitoyenCompetenceIdAndStatut(cc.getId(), StatutValidation.EN_ATTENTE)).thenReturn(true);

        service.decider(demandeEnAttente().getId(), StatutValidation.REJETEE, "Preuve illisible", null, null);

        assertEquals(EN_COURS, cc.getEtat());
    }

    @Test
    void uneContestationQuiAnnuleLaDecisionFavorableRejetteLaCompetence() {
        cc.setEtat(EtatCompetence.VALIDEE);
        Validation ancienne = new Validation();
        ancienne.setCitoyenCompetence(cc);
        ancienne.setStatut(StatutValidation.APPROUVEE);

        service.decisionCorrective(ancienne, StatutValidation.REJETEE, "Contestation acceptée", null, new Utilisateur());

        assertEquals(REJETEE, cc.getEtat());
        assertNull(cc.getValideeLe());
        verify(journal).tracer(eq(cc), eq(VALIDEE), eq(ActionJournal.CORRECTION), any(), eq("Contestation acceptée"), any());
    }
}
