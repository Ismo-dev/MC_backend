package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.dto.ChangementMotDePasseRequest;
import odk.malicompetences.backend.auth.dto.LoginRequest;

import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UtilisateurRepository utilisateurRepository;
    private JwtService jwtService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private AuthService service;
    private Utilisateur utilisateur;

    @BeforeEach
    void setUp() {
        utilisateurRepository = mock(UtilisateurRepository.class);
        jwtService = mock(JwtService.class);
        service = new AuthService(utilisateurRepository, passwordEncoder, jwtService);

        utilisateur = new Utilisateur();
        utilisateur.setId(UUID.randomUUID());
        utilisateur.setTelephone("+22370000000");
        utilisateur.setPasswordHash(passwordEncoder.encode("ancien-mdp-123"));
        utilisateur.setTelephoneVerifieLe(LocalDateTime.now());
        when(utilisateurRepository.findByTelephone(any())).thenReturn(Optional.of(utilisateur));
        when(utilisateurRepository.findById(utilisateur.getId())).thenReturn(Optional.of(utilisateur));
        when(jwtService.generateToken(any())).thenReturn("jeton");
    }

    @Test
    void connexionAvecLeBonMotDePasseOuvreLaSession() {
        assertEquals("jeton", service.login(new LoginRequest("70000000", "ancien-mdp-123")).token());
    }

    @Test
    void mauvaisMotDePasseEstRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> service.login(new LoginRequest("70000000", "mauvais")));
    }

    @Test
    void compteNonVerifieNOuvrePasDeSession() {
        utilisateur.setTelephoneVerifieLe(null);
        assertThrows(CompteNonVerifieException.class,
                () -> service.login(new LoginRequest("70000000", "ancien-mdp-123")));
        verifyNoInteractions(jwtService);
    }

    @Test
    void changementDuMotDePasse() {
        service.changerMotDePasse(utilisateur.getId(),
                new ChangementMotDePasseRequest(utilisateur.getId(), "ancien-mdp-123", "nouveau-mdp-123"));
        assertTrue(passwordEncoder.matches("nouveau-mdp-123", utilisateur.getPasswordHash()));
    }

    @Test
    void personneNeChangeLeMotDePasseDUnAutreCompte() {
        assertThrows(AccessDeniedException.class, () -> service.changerMotDePasse(UUID.randomUUID(),
                new ChangementMotDePasseRequest(utilisateur.getId(), "ancien-mdp-123", "nouveau-mdp-123")));
    }
}
