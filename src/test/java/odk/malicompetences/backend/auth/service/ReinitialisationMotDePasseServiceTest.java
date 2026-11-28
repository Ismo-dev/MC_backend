package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.entity.CanalVerification;
import odk.malicompetences.backend.auth.dto.ForgotPasswordRequest;
import odk.malicompetences.backend.auth.dto.ResetPasswordRequest;
import odk.malicompetences.backend.auth.entity.ResetPasswordToken;
import odk.malicompetences.backend.auth.repository.ResetPasswordTokenRepository;

import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReinitialisationMotDePasseServiceTest {

    private UtilisateurRepository utilisateurRepository;
    private ResetPasswordTokenRepository tokenRepository;
    private EnvoiCodeOtp envoi;
    private VerificationService verificationService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private ReinitialisationMotDePasseService service;
    private Utilisateur utilisateur;

    @BeforeEach
    void setUp() {
        utilisateurRepository = mock(UtilisateurRepository.class);
        tokenRepository = mock(ResetPasswordTokenRepository.class);
        envoi = mock(EnvoiCodeOtp.class);
        verificationService = mock(VerificationService.class);
        service = new ReinitialisationMotDePasseService(utilisateurRepository, tokenRepository, passwordEncoder,
                envoi, verificationService);

        utilisateur = new Utilisateur();
        utilisateur.setId(UUID.randomUUID());
        utilisateur.setTelephone("+22370000000");
        utilisateur.setEmail("awa@example.com");
        when(utilisateurRepository.findByTelephone(any())).thenReturn(Optional.of(utilisateur));
        when(utilisateurRepository.findByEmail("awa@example.com")).thenReturn(Optional.of(utilisateur));
        when(tokenRepository.findFirstByUtilisateurIdOrderByDateCreationDesc(any())).thenReturn(Optional.empty());
        when(tokenRepository.countByUtilisateurIdAndDateCreationAfter(any(), any())).thenReturn(0L);
    }

    private ResetPasswordToken jeton(String code, CanalVerification canal) {
        ResetPasswordToken jeton = new ResetPasswordToken();
        jeton.setUtilisateurId(utilisateur.getId());
        jeton.setCanal(canal);
        jeton.setCodeHash(passwordEncoder.encode(code));
        jeton.setExpireLe(LocalDateTime.now().plusMinutes(10));
        when(tokenRepository.findFirstByUtilisateurIdAndUtiliseFalseOrderByDateCreationDesc(utilisateur.getId()))
                .thenReturn(Optional.of(jeton));
        return jeton;
    }

    @Test
    void compteInconnuNeDeclencheAucunEnvoi() {
        when(utilisateurRepository.findByTelephone(any())).thenReturn(Optional.empty());
        when(utilisateurRepository.findByEmail(any())).thenReturn(Optional.empty());

        service.demander(new ForgotPasswordRequest("70000000"));

        verifyNoInteractions(envoi);
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void demandeParTelephoneEnvoieUnCodeASixChiffresParSms() {
        service.demander(new ForgotPasswordRequest("70000000"));

        ArgumentCaptor<ResetPasswordToken> captor = ArgumentCaptor.forClass(ResetPasswordToken.class);
        verify(tokenRepository).save(captor.capture());
        assertEquals(CanalVerification.TELEPHONE, captor.getValue().getCanal());
        verify(tokenRepository).invaliderTous(utilisateur.getId());
        verify(envoi).envoyer(eq(utilisateur), eq(CanalVerification.TELEPHONE), matches("\\d{6}"));
    }

    @Test
    void demandeParEmailEnvoieLeCodeParEmail() {
        service.demander(new ForgotPasswordRequest("awa@example.com"));

        verify(envoi).envoyer(eq(utilisateur), eq(CanalVerification.EMAIL), matches("\\d{6}"));
    }

    @Test
    void secondeDemandeDansLaMinuteEstIgnoreeSansErreur() {
        ResetPasswordToken recent = new ResetPasswordToken();
        recent.setDateCreation(LocalDateTime.now().minusSeconds(10));
        when(tokenRepository.findFirstByUtilisateurIdOrderByDateCreationDesc(utilisateur.getId()))
                .thenReturn(Optional.of(recent));

        assertDoesNotThrow(() -> service.demander(new ForgotPasswordRequest("70000000")));

        verifyNoInteractions(envoi);
    }

    @Test
    void auDelaDuQuotaJournalierAucunCodeNEstEnvoye() {
        when(tokenRepository.countByUtilisateurIdAndDateCreationAfter(eq(utilisateur.getId()), any()))
                .thenReturn((long) ReinitialisationMotDePasseService.MAX_DEMANDES_PAR_JOUR);

        assertDoesNotThrow(() -> service.demander(new ForgotPasswordRequest("70000000")));

        verifyNoInteractions(envoi);
    }

    @Test
    void codeFauxIncrementeLesTentativesEtEstRefuse() {
        ResetPasswordToken jeton = jeton("123456", CanalVerification.TELEPHONE);

        assertThrows(IllegalArgumentException.class, () -> service.reinitialiser(
                new ResetPasswordRequest("70000000", "000000", "nouveau-mdp-123")));

        assertEquals(1, jeton.getTentatives());
        assertFalse(jeton.isUtilise());
    }

    @Test
    void apresCinqEssaisLeBonCodeEstAussiRefuse() {
        ResetPasswordToken jeton = jeton("123456", CanalVerification.TELEPHONE);
        jeton.setTentatives(ReinitialisationMotDePasseService.MAX_TENTATIVES_CODE);

        assertThrows(IllegalArgumentException.class, () -> service.reinitialiser(
                new ResetPasswordRequest("70000000", "123456", "nouveau-mdp-123")));
    }

    /** Régression : se présenter avec son email ne doit pas faire vérifier l'email si le code est parti par SMS. */
    @Test
    void seulLeContactQuiARecuLeCodeEstMarqueVerifie() {
        ResetPasswordToken jeton = jeton("123456", CanalVerification.TELEPHONE);

        service.reinitialiser(new ResetPasswordRequest("awa@example.com", "123456", "nouveau-mdp-123"));

        verify(verificationService).marquerVerifie(utilisateur, CanalVerification.TELEPHONE);
        verify(verificationService, never()).marquerVerifie(utilisateur, CanalVerification.EMAIL);
        assertTrue(jeton.isUtilise());
        assertTrue(passwordEncoder.matches("nouveau-mdp-123", utilisateur.getPasswordHash()));
    }

    @Test
    void unCompteDesactiveNePeutPasReinitialiserSonMotDePasse() {
        utilisateur.setActif(false);
        jeton("123456", CanalVerification.TELEPHONE);

        assertThrows(IllegalArgumentException.class, () -> service.reinitialiser(
                new ResetPasswordRequest("70000000", "123456", "nouveau-mdp-123")));
        verifyNoInteractions(verificationService);
    }
}
