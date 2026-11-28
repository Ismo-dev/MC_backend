package odk.malicompetences.backend.auth.controller;

import jakarta.validation.Valid;
import odk.malicompetences.backend.auth.dto.*;
import odk.malicompetences.backend.auth.service.SessionAuthService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Authentification : inscription, vérification, connexion, mots de passe, session. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final SessionAuthService service;

    public AuthController(SessionAuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public InscriptionResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.inscrire(request);
    }

    /** Vérification du téléphone ou de l'email : le bon code ouvre le compte et la session. */
    @PostMapping("/verify-otp")
    public LoginResponse verifierOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return service.verifierOtp(request);
    }

    /** Nouveau code : toujours 204, que le compte existe ou non (une minute minimum entre deux envois). */
    @PostMapping("/resend-otp")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renvoyerOtp(@Valid @RequestBody ResendOtpRequest request) {
        service.renvoyerOtp(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.connecter(request);
    }

    /** Tout compte connecté change son propre mot de passe. */
    @PutMapping("/mot-de-passe")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changerMotDePasse(@Valid @RequestBody ChangementMotDePasseRequest request) {
        service.changerMotDePasse(request);
    }

    /** Renouvellement de session : échange un jeton de renouvellement valide contre un nouvel accès. */
    @PostMapping("/refresh")
    public LoginResponse renouveler(@Valid @RequestBody RefreshRequest request) {
        return service.renouveler(request);
    }

    /** Déconnexion : le jeton est révoqué côté serveur, il ne peut plus être réutilisé. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization,
                       @RequestBody(required = false) RefreshRequest corps) {
        service.deconnecter(authorization, corps);
    }

    /** « Activer mon compte » (compte créé par une organisation, import par cohorte). */
    @PostMapping("/activation")
    public LoginResponse activer(@Valid @RequestBody ActivationCompteRequest request) {
        return service.activer(request);
    }

    /** Mot de passe oublié, étape 1 : toujours 204, que le compte existe ou non. */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void motDePasseOublie(@Valid @RequestBody ForgotPasswordRequest request) {
        service.demanderReinitialisation(request);
    }

    /** Mot de passe oublié, étape 2 : code + nouveau mot de passe. */
    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reinitialiserMotDePasse(@Valid @RequestBody ResetPasswordRequest request) {
        service.reinitialiserMotDePasse(request);
    }
}
