package odk.malicompetences.backend.competence.service;

import static org.mockito.ArgumentMatchers.isNull;

import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.ArgumentMatchers.anyString;

import odk.malicompetences.backend.validation.service.JournalValidationService;

import odk.malicompetences.backend.validation.entity.ActionJournal;

import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class RevalidationPlanifieeTest {

    @Test
    void lesValidationsEchuesPassentEnARevalider() {
        CitoyenCompetenceRepository repository = mock(CitoyenCompetenceRepository.class);
        Clock horloge = Clock.fixed(Instant.parse("2026-11-23T02:30:00Z"), ZoneOffset.UTC);
        LocalDate aujourdHui = LocalDate.of(2026, 11, 23);
        CitoyenCompetence echue = new CitoyenCompetence();
        echue.setEtat(EtatCompetence.VALIDEE);
        echue.setValideJusquau(aujourdHui.minusDays(3));
        when(repository.findByEtatAndValideJusquauBefore(EtatCompetence.VALIDEE, aujourdHui)).thenReturn(List.of(echue));

        JournalValidationService journal = mock(JournalValidationService.class);
        int nombre = new RevalidationPlanifiee(repository, journal, horloge).marquerEcheancesDepassees();

        assertEquals(1, nombre);
        assertEquals(EtatCompetence.A_REVALIDER, echue.getEtat());
        verify(repository).save(echue);
        verify(journal).tracerSysteme(eq(echue), eq(EtatCompetence.VALIDEE), eq(ActionJournal.ECHEANCE), isNull(), anyString());
    }
}
