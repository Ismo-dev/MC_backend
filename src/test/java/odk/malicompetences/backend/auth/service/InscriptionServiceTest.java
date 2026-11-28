package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.entity.CanalVerification;
import odk.malicompetences.backend.auth.dto.InscriptionResponse;
import odk.malicompetences.backend.auth.dto.RegisterRequest;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.citoyen.entity.Sexe;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.repository.CommuneRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InscriptionServiceTest {

    private UtilisateurRepository utilisateurRepository;
    private CitoyenRepository citoyenRepository;
    private OrganisationRepository organisationRepository;
    private VerificationService verificationService;
    private InscriptionService service;

    @BeforeEach
    void setUp() {
        utilisateurRepository = mock(UtilisateurRepository.class);
        citoyenRepository = mock(CitoyenRepository.class);
        organisationRepository = mock(OrganisationRepository.class);
        CommuneRepository communeRepository = mock(CommuneRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        verificationService = mock(VerificationService.class);

        when(communeRepository.findById(any())).thenReturn(Optional.of(new Commune()));
        when(passwordEncoder.encode(any())).thenReturn("hash-bcrypt");
        when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(invocation -> {
            Utilisateur utilisateur = invocation.getArgument(0);
            utilisateur.setId(UUID.randomUUID());
            return utilisateur;
        });
        when(verificationService.envoyerTous(any())).thenReturn(List.of(CanalVerification.TELEPHONE));

        service = new InscriptionService(utilisateurRepository, passwordEncoder, verificationService, List.of(
                new ProfilCitoyenInitialiseur(citoyenRepository, communeRepository),
                new ProfilOrganisationInitialiseur(organisationRepository, communeRepository)));
    }

    private static RegisterRequest citoyen(String nom) {
        return new RegisterRequest(" 70000000 ", "TEST@EXAMPLE.COM", "motdepasse123", Role.CITOYEN,
                nom, "Awa", Sexe.FEMME, null, UUID.randomUUID(), null, null, null, true);
    }

    @Test
    void inscriptionCitoyenCreeLeCompteLePasseportEtEnvoieLesCodes() {
        InscriptionResponse reponse = service.inscrire(citoyen("Diallo"));

        ArgumentCaptor<Citoyen> captor = ArgumentCaptor.forClass(Citoyen.class);
        verify(citoyenRepository).save(captor.capture());
        Citoyen citoyen = captor.getValue();
        assertEquals("Diallo", citoyen.getNom());
        assertEquals(Sexe.FEMME, citoyen.getSexe());
        assertTrue(citoyen.getCodePasseport().matches("MC-\\d{4}-[A-F0-9]{6}"));
        assertEquals("test@example.com", citoyen.getUtilisateur().getEmail());
        assertEquals("hash-bcrypt", citoyen.getUtilisateur().getPasswordHash());
        assertNotNull(reponse.utilisateurId());
        verify(verificationService).envoyerTous(citoyen.getUtilisateur());
        verifyNoInteractions(organisationRepository);
    }

    @Test
    void inscriptionCitoyenSansNomEstRefuseeAvantCreationDuCompte() {
        assertThrows(IllegalArgumentException.class, () -> service.inscrire(citoyen(" ")));
        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
        verifyNoInteractions(citoyenRepository, verificationService);
    }

    @Test
    void inscriptionSansAccepterLesConditionsEstRefusee() {
        RegisterRequest request = new RegisterRequest("70000000", null, "motdepasse123", Role.CITOYEN,
                "Diallo", "Awa", Sexe.FEMME, null, UUID.randomUUID(), null, null, null, false);
        assertThrows(IllegalArgumentException.class, () -> service.inscrire(request));
        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void unRoleNonPublicNePeutPasEtreCreeParInscription() {
        RegisterRequest request = new RegisterRequest("70000000", null, "motdepasse123", Role.SUPER_ADMIN,
                "Diallo", "Awa", Sexe.FEMME, null, UUID.randomUUID(), null, null, null, true);
        assertThrows(IllegalArgumentException.class, () -> service.inscrire(request));
        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void unNumeroDejaUtiliseEstRefuse() {
        when(utilisateurRepository.existsByTelephone(any())).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.inscrire(citoyen("Diallo")));
        verify(utilisateurRepository, never()).save(any(Utilisateur.class));
    }

    @Test
    void inscriptionOrganisationCreeUnProfilEnAttente() {
        RegisterRequest request = new RegisterRequest("76000000", null, "motdepasse123", Role.ORGANISATION,
                null, null, null, null, null, "Atelier Sugu", "Atelier local", null, true);

        service.inscrire(request);

        ArgumentCaptor<Organisation> captor = ArgumentCaptor.forClass(Organisation.class);
        verify(organisationRepository).save(captor.capture());
        assertEquals("Atelier Sugu", captor.getValue().getNom());
        assertEquals(StatutOrganisation.EN_ATTENTE, captor.getValue().getStatut());
        verifyNoInteractions(citoyenRepository);
    }
}
