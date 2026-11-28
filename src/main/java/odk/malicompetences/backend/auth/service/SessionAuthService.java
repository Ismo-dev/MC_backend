package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.dto.*;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.common.security.JwtService;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Parcours d'authentification exposés par l'API : inscription, vérification, connexion (avec limitation des
 * tentatives), activation, changement et réinitialisation du mot de passe, renouvellement et déconnexion.
 */
@Service
public class SessionAuthService {

    private final AuthService auth;
    private final InscriptionService inscription;
    private final RepriseCompteEnAttenteService reprise;
    private final ReinitialisationMotDePasseService reinitialisation;
    private final JwtService jwt;
    private final LoginAttemptLimiter limiteur;
    private final RefreshTokenService renouvellement;
    private final VerificationService verification;
    private final ActivationCompteService activation;

    public SessionAuthService(AuthService auth, InscriptionService inscription, RepriseCompteEnAttenteService reprise,
                              ReinitialisationMotDePasseService reinitialisation, JwtService jwt,
                              LoginAttemptLimiter limiteur, RefreshTokenService renouvellement,
                              VerificationService verification, ActivationCompteService activation) {
        this.auth = auth;
        this.inscription = inscription;
        this.reprise = reprise;
        this.reinitialisation = reinitialisation;
        this.jwt = jwt;
        this.limiteur = limiteur;
        this.renouvellement = renouvellement;
        this.verification = verification;
        this.activation = activation;
    }

    /** Décision D8 : une auto-inscription vérifiée par code reprend le compte en attente créé pour cette personne. */
    public InscriptionResponse inscrire(RegisterRequest request) {
        return reprise.tenter(request).orElseGet(() -> inscription.inscrire(request));
    }

    /** Le bon code ouvre le compte et la session. */
    public LoginResponse verifierOtp(VerifyOtpRequest request) {
        return avecRenouvellement(auth.ouvrirSession(verification.verifier(request)));
    }

    public void renvoyerOtp(ResendOtpRequest request) {
        verification.renvoyer(request);
    }

    public LoginResponse connecter(LoginRequest request) {
        return limite("", request.identifiant(), () -> avecRenouvellement(auth.login(request)));
    }

    /** Le code reçu vaut consentement ; le citoyen choisit son mot de passe et sa session s'ouvre. */
    public LoginResponse activer(ActivationCompteRequest request) {
        return limite("activation:", request.identifiant(), () -> {
            Utilisateur compte = activation.activer(request);
            return avecRenouvellement(auth.ouvrirSession(compte));
        });
    }

    /** Les autres appareils doivent ensuite se reconnecter avec le nouveau mot de passe. */
    public void changerMotDePasse(ChangementMotDePasseRequest request) {
        UUID moi = Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identité de session invalide."));
        auth.changerMotDePasse(moi, request);
        renouvellement.revoquerTous(moi);
    }

    public LoginResponse renouveler(RefreshRequest request) {
        return renouvellement.renouveler(request.refreshToken());
    }

    /** Révoque le jeton d'accès et coupe la chaîne de renouvellement (un jeton volé ne rouvre pas la session). */
    public void deconnecter(String enteteAuthorization, RefreshRequest corps) {
        if (enteteAuthorization != null && enteteAuthorization.startsWith("Bearer ")) {
            jwt.revoquer(enteteAuthorization.substring(7));
        }
        if (corps != null) {
            renouvellement.revoquer(corps.refreshToken());
        }
    }

    public void demanderReinitialisation(ForgotPasswordRequest request) {
        reinitialisation.demander(request);
    }

    public void reinitialiserMotDePasse(ResetPasswordRequest request) {
        renouvellement.revoquerTous(reinitialisation.reinitialiser(request));
    }

    private LoginResponse avecRenouvellement(LoginResponse reponse) {
        UUID utilisateurId = jwt.extractUtilisateurId(reponse.token());
        return new LoginResponse(reponse.token(), renouvellement.emettre(utilisateurId), jwt.getExpiration());
    }

    /** Tentatives limitées par identifiant : un échec (identifiant ou code faux) est compté, un succès remet à zéro. */
    private LoginResponse limite(String prefixe, String identifiant, Supplier<LoginResponse> action) {
        String cle = prefixe + identifiant.trim().toLowerCase(Locale.ROOT);
        limiteur.verifier(cle);
        try {
            LoginResponse reponse = action.get();
            limiteur.reussite(cle);
            return reponse;
        } catch (IllegalArgumentException exception) {
            limiteur.echec(cle);
            throw exception;
        }
    }
}
