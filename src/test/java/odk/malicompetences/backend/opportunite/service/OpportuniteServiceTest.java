package odk.malicompetences.backend.opportunite.service;

import odk.malicompetences.backend.opportunite.entity.Opportunite;
import org.junit.jupiter.api.AfterEach;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import odk.malicompetences.backend.opportunite.repository.CategorieOpportuniteRepository;
import odk.malicompetences.backend.opportunite.mapper.OpportuniteMapper;
import odk.malicompetences.backend.opportunite.repository.OpportuniteRepository;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OpportuniteServiceTest {

    private OpportuniteRepository repository;
    private CategorieOpportuniteRepository categorieRepository;
    private OpportuniteMapper mapper;
    private OpportuniteService service;

    @BeforeEach
    void setUp() {
        repository = mock(OpportuniteRepository.class);
        categorieRepository = mock(CategorieOpportuniteRepository.class);
        mapper = mock(OpportuniteMapper.class);
        service = new OpportuniteService(repository, categorieRepository, mapper);
    }

    @Test
    void listePubliqueDemandeUniquementLesOpportunitesPublieesEtNonExpirees() {
        when(repository.findVisibles(eq(StatutOpportunite.PUBLIEE), any(LocalDate.class)))
                .thenReturn(List.of());

        assertTrue(service.listerToutes().isEmpty());

        verify(repository).findVisibles(eq(StatutOpportunite.PUBLIEE), any(LocalDate.class));
        verify(repository, never()).findAll();
    }

    @Test
    void detailPublicMasqueUneOpportuniteNonVisible() {
        UUID id = UUID.randomUUID();
        when(repository.findVisibleById(eq(id), eq(StatutOpportunite.PUBLIEE), any(LocalDate.class)))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.trouverParId(id));
    }

    private static void connecter(UUID id, String... autorites) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                id.toString(), null, java.util.Arrays.stream(autorites).map(SimpleGrantedAuthority::new).toList()));
    }

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void lAdministrationNationaleGereToutesLesOpportunites() {
        connecter(UUID.randomUUID(), "ROLE_SUPER_ADMIN", "opportunity:publish");
        when(repository.findAll()).thenReturn(List.of());

        assertTrue(service.listerPourGestion().isEmpty());
        verify(repository).findAll();
    }

    @Test
    void unPartenaireHabiliteNeVoitQueSesAnnonces() {
        UUID partenaire = UUID.randomUUID();
        connecter(partenaire, "ROLE_ORGANISATION", "opportunity:publish");
        when(repository.findByPublieeParId(partenaire)).thenReturn(List.of());

        service.listerPourGestion();

        verify(repository).findByPublieeParId(partenaire);
        verify(repository, never()).findAll();
    }

    @Test
    void unPartenaireNeModifiePasLAnnonceDUnAutre() {
        connecter(UUID.randomUUID(), "ROLE_ORGANISATION", "opportunity:publish");
        Opportunite autre = new Opportunite();
        autre.setPublieeParId(UUID.randomUUID());
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(autre));

        assertThrows(ResourceNotFoundException.class, () -> service.supprimerOpportunite(id));
        verify(repository, never()).deleteById(any());
    }

    @Test
    void unPartenaireSupprimeSaPropreAnnonce() {
        UUID partenaire = UUID.randomUUID();
        connecter(partenaire, "ROLE_ORGANISATION", "opportunity:publish");
        Opportunite sienne = new Opportunite();
        sienne.setPublieeParId(partenaire);
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(sienne));

        service.supprimerOpportunite(id);

        verify(repository).deleteById(id);
    }

    @Test
    void uneAnnonceSansAuteurNestGereeQueParLAdministration() {
        connecter(UUID.randomUUID(), "ROLE_ORGANISATION", "opportunity:publish");
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(new Opportunite()));

        assertThrows(ResourceNotFoundException.class, () -> service.trouverPourGestion(id));
    }
}
