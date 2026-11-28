package odk.malicompetences.backend.validation.service;

import odk.malicompetences.backend.validation.dto.CitoyenValidationResponse;

import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;
import odk.malicompetences.backend.validation.mapper.ValidationMapper;
import odk.malicompetences.backend.validation.repository.ValidationRepository;
import odk.malicompetences.backend.validation.service.ValidationService;

import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.preuve.repository.PreuveRepository;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CitoyenValidationServiceTest {

    private final ValidationRepository validationRepository = mock(ValidationRepository.class);
    private final ValidationService service = new ValidationService(
            validationRepository,
            mock(CitoyenCompetenceRepository.class),
            mock(PreuveRepository.class),
            mock(UtilisateurRepository.class),
            mock(CentreRepository.class),
            new ValidationMapper(),
            mock(JournalValidationService.class)
    );

    @Test
    void listMineFiltreParCitoyenEtRetourneUnDtoSansTelephoneEvaluateur() {
        UUID citoyenId = UUID.randomUUID();
        Validation validation = validation(citoyenId);
        when(validationRepository.findByCitoyenCompetenceCitoyenId(
                eq(citoyenId), any(PageRequest.class)
        )).thenReturn(new PageImpl<>(List.of(validation)));

        var page = service.listerPourCitoyen(citoyenId, null, 0, 20);

        assertEquals(1, page.getTotalElements());
        CitoyenValidationResponse response = page.getContent().getFirst();
        assertEquals("Menuiserie", response.competenceNom());
        assertEquals(StatutValidation.APPROUVEE, response.statut());
        assertEquals("Évaluateur", response.validateurLabel());
        assertEquals(validation.getDateDemande(), response.dateDemande());
        verify(validationRepository).findByCitoyenCompetenceCitoyenId(
                citoyenId, PageRequest.of(
                        0, 20, org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC,
                                "dateDemande"
                        )
                )
        );
    }

    @Test
    void listMineAppliqueLeFiltreStatutEtRefuseUnePaginationNonSure() {
        UUID citoyenId = UUID.randomUUID();
        when(validationRepository.findByCitoyenCompetenceCitoyenIdAndStatut(
                eq(citoyenId), eq(StatutValidation.REJETEE), any(PageRequest.class)
        )).thenReturn(new PageImpl<>(List.of()));

        assertTrue(service.listerPourCitoyen(
                citoyenId, StatutValidation.REJETEE, 0, 25
        ).isEmpty());
        verify(validationRepository).findByCitoyenCompetenceCitoyenIdAndStatut(
                eq(citoyenId), eq(StatutValidation.REJETEE), any(PageRequest.class)
        );
        assertThrows(IllegalArgumentException.class, () ->
                service.listerPourCitoyen(citoyenId, null, 0, 101));
    }

    private Validation validation(UUID citoyenId) {
        var citoyen = new odk.malicompetences.backend.citoyen.entity.Citoyen();
        citoyen.setId(citoyenId);
        Competence competence = new odk.malicompetences.backend.competence.entity.CompetenceOperationnelle();
        competence.setNom("Menuiserie");
        CitoyenCompetence citoyenCompetence = new CitoyenCompetence();
        citoyenCompetence.setId(UUID.randomUUID());
        citoyenCompetence.setCitoyen(citoyen);
        citoyenCompetence.setCompetence(competence);

        Validation validation = new Validation();
        validation.setId(UUID.randomUUID());
        validation.setCitoyenCompetence(citoyenCompetence);
        validation.setType(TypeValidation.VALIDATION_PRATIQUE);
        validation.setStatut(StatutValidation.APPROUVEE);
        validation.setDateDemande(LocalDateTime.now().minusDays(1));
        validation.setDateValidation(LocalDateTime.now());
        return validation;
    }
}
