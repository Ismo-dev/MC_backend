package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.entity.CanalVerification;
import odk.malicompetences.backend.auth.dto.ForgotPasswordRequest;
import odk.malicompetences.backend.auth.dto.ResetPasswordRequest;
import odk.malicompetences.backend.auth.entity.ResetPasswordToken;
import odk.malicompetences.backend.auth.repository.ResetPasswordTokenRepository;

import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * « Mot de passe oublié » : émission du code (étape 1) puis contrôle du code et nouveau mot de passe (étape 2).
 * <p>
 * Protection contre l'essai en rafale : 5 essais par code, une minute minimum entre deux codes et
 * {@value #MAX_DEMANDES_PAR_JOUR} codes au plus par compte sur 24 h. Les refus de l'étape 1 sont silencieux
 * (même réponse que le compte existe ou non).
 */
@Service
@Transactional
public class ReinitialisationMotDePasseService {

    private static final Logger log = LoggerFactory.getLogger(ReinitialisationMotDePasseService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    static final int VALIDITE_CODE_MINUTES = 15;
    static final int MAX_TENTATIVES_CODE = 5;
    static final int DELAI_RENVOI_SECONDES = 60;
    static final int MAX_DEMANDES_PAR_JOUR = 5;

    private final UtilisateurRepository utilisateurRepository;
    private final ResetPasswordTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EnvoiCodeOtp envoi;
    private final VerificationService verificationService;

    public ReinitialisationMotDePasseService(UtilisateurRepository utilisateurRepository,
                                             ResetPasswordTokenRepository resetTokenRepository,
                                             PasswordEncoder passwordEncoder,
                                             EnvoiCodeOtp envoi,
                                             VerificationService verificationService) {
        this.utilisateurRepository = utilisateurRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.envoi = envoi;
        this.verificationService = verificationService;
    }

    /** Étape 1 : ne révèle pas si le compte existe (aucune erreur dans les deux cas). */
    public void demander(ForgotPasswordRequest request) {
        Optional<Utilisateur> trouve = AuthIdentifiant.chercher(utilisateurRepository, request.identifiant());
        if (trouve.isEmpty() || !trouve.get().isActif()) {
            return;
        }
        Utilisateur utilisateur = trouve.get();
        LocalDateTime maintenant = LocalDateTime.now();
        if (demandeTropRecente(utilisateur.getId(), maintenant) || quotaJournalierAtteint(utilisateur.getId(), maintenant)) {
            return;
        }
        resetTokenRepository.invaliderTous(utilisateur.getId());

        CanalVerification canal = canalPour(utilisateur, request.identifiant());
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        ResetPasswordToken jeton = new ResetPasswordToken();
        jeton.setUtilisateurId(utilisateur.getId());
        jeton.setCanal(canal);
        jeton.setCodeHash(passwordEncoder.encode(code));
        jeton.setExpireLe(maintenant.plusMinutes(VALIDITE_CODE_MINUTES));
        resetTokenRepository.save(jeton);

        envoi.envoyer(utilisateur, canal, code);
    }

    /** Étape 2 : vérifie le code (avec compteur d'essais) puis change le mot de passe. Retourne l'id du compte. */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public UUID reinitialiser(ResetPasswordRequest request) {
        Utilisateur utilisateur = AuthIdentifiant.chercher(utilisateurRepository, request.identifiant())
                .filter(Utilisateur::isActif)
                .orElseThrow(ReinitialisationMotDePasseService::codeInvalide);
        ResetPasswordToken jeton = resetTokenRepository
                .findFirstByUtilisateurIdAndUtiliseFalseOrderByDateCreationDesc(utilisateur.getId())
                .orElseThrow(ReinitialisationMotDePasseService::codeInvalide);

        if (jeton.getExpireLe().isBefore(LocalDateTime.now()) || jeton.getTentatives() >= MAX_TENTATIVES_CODE) {
            throw codeInvalide();
        }
        if (!passwordEncoder.matches(request.code().trim(), jeton.getCodeHash())) {
            jeton.setTentatives(jeton.getTentatives() + 1);
            resetTokenRepository.save(jeton);
            throw codeInvalide();
        }

        utilisateur.setPasswordHash(passwordEncoder.encode(request.motDePasse()));
        // Le code est parti sur ce contact précis : le recevoir prouve qu'il appartient à la personne.
        verificationService.marquerVerifie(utilisateur, jeton.getCanal());
        jeton.setUtilise(true);
        resetTokenRepository.save(jeton);
        return utilisateur.getId();
    }

    /** Email si la personne s'identifie par son email et qu'il est enregistré ; sinon le téléphone. */
    static CanalVerification canalPour(Utilisateur utilisateur, String identifiantSaisi) {
        boolean saisieEmail = identifiantSaisi != null && identifiantSaisi.contains("@");
        boolean emailConnu = utilisateur.getEmail() != null && !utilisateur.getEmail().isBlank();
        return saisieEmail && emailConnu ? CanalVerification.EMAIL : CanalVerification.TELEPHONE;
    }

    private boolean demandeTropRecente(UUID utilisateurId, LocalDateTime maintenant) {
        return resetTokenRepository.findFirstByUtilisateurIdOrderByDateCreationDesc(utilisateurId)
                .map(dernier -> dernier.getDateCreation() != null
                        && dernier.getDateCreation().plusSeconds(DELAI_RENVOI_SECONDES).isAfter(maintenant))
                .orElse(false);
    }

    private boolean quotaJournalierAtteint(UUID utilisateurId, LocalDateTime maintenant) {
        long recentes = resetTokenRepository.countByUtilisateurIdAndDateCreationAfter(utilisateurId, maintenant.minusHours(24));
        if (recentes >= MAX_DEMANDES_PAR_JOUR) {
            log.warn("Réinitialisation refusée : {} codes déjà demandés en 24 h pour le compte {}", recentes, utilisateurId);
            return true;
        }
        return false;
    }

    private static IllegalArgumentException codeInvalide() {
        return new IllegalArgumentException("Code incorrect ou expiré");
    }
}
