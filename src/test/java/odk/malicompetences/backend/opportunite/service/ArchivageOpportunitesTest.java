package odk.malicompetences.backend.opportunite.service;

import odk.malicompetences.backend.competence.entity.BrancheActivite;
import odk.malicompetences.backend.opportunite.entity.Opportunite;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;
import odk.malicompetences.backend.opportunite.repository.OpportuniteRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArchivageOpportunitesTest {

    @Test
    void lesAnnoncesPublieesExpireesSontArchivees() {
        OpportuniteRepository repository = mock(OpportuniteRepository.class);
        LocalDate aujourdHui = LocalDate.of(2026, 11, 24);
        Opportunite expiree = new Opportunite();
        expiree.setStatut(StatutOpportunite.PUBLIEE);
        expiree.setDateExpiration(aujourdHui.minusDays(1));
        when(repository.findByStatutAndDateExpirationBefore(StatutOpportunite.PUBLIEE, aujourdHui)).thenReturn(List.of(expiree));

        int nombre = new ArchivageOpportunites(repository,
                Clock.fixed(Instant.parse("2026-11-24T01:15:00Z"), ZoneOffset.UTC)).archiverExpirees();

        assertEquals(1, nombre);
        assertEquals(StatutOpportunite.ARCHIVEE, expiree.getStatut());
        verify(repository).save(expiree);
    }

    @Test
    void uneAnnonceCibleeSurUnSecteurNEstProposeeQuAuxCitoyensDeCeSecteur() {
        UUID agro = UUID.randomUUID(), energie = UUID.randomUUID();
        Opportunite tousSecteurs = new Opportunite();
        Opportunite surAgro = new Opportunite();
        BrancheActivite secteur = new BrancheActivite();
        secteur.setId(agro);
        surAgro.setSecteur(secteur);

        assertTrue(CandidatureService.concerneSecteurs(tousSecteurs, Set.of(energie)));
        assertTrue(CandidatureService.concerneSecteurs(surAgro, Set.of(agro, energie)));
        assertFalse(CandidatureService.concerneSecteurs(surAgro, Set.of(energie)));
        assertTrue(CandidatureService.concerneSecteurs(surAgro, Set.of()), "sans compétence déclarée : tout est proposé");
    }
}
