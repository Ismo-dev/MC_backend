package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.auth.dto.EnrolementAssisteResponse;
import odk.malicompetences.backend.auth.dto.RegisterRequest;
import odk.malicompetences.backend.auth.entity.CodeConsentement;
import odk.malicompetences.backend.auth.repository.CodeConsentementRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.otp.PolitiqueOtp;
import odk.malicompetences.backend.messagerie.entity.TypeDestinataire;
import odk.malicompetences.backend.messagerie.service.MessagerieService;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

/**
 * Enrôlement assisté (cahier des charges v2.0, §4.1 et permission agent:assisted_signup) : un agent habilité crée
 * le profil d'un tiers ; l'activation est conditionnée à la saisie du code de consentement reçu par le citoyen
 * (WhatsApp/SMS). Le citoyen communique le code à l'agent, qui le saisit : le compte s'ouvre, le consentement et la
 * possession du numéro sont prouvés et datés.
 */
@Service
@Transactional
public class EnrolementAssisteService {

    static final int VALIDITE_MINUTES = 15;
    static final int MAX_TENTATIVES = 5;
    static final int DELAI_RENVOI_SECONDES = 60;
    private static final SecureRandom HASARD = new SecureRandom();

    private final InscriptionService inscription;
    private final CodeConsentementRepository codes;
    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder passwordEncoder;
    private final MessagerieService messagerie;
    private final AuditLogService audit;

    public EnrolementAssisteService(InscriptionService inscription, CodeConsentementRepository codes,
                                    UtilisateurRepository utilisateurs, PasswordEncoder passwordEncoder,
                                    MessagerieService messagerie, AuditLogService audit) {
        this.inscription = inscription;
        this.codes = codes;
        this.utilisateurs = utilisateurs;
        this.passwordEncoder = passwordEncoder;
        this.messagerie = messagerie;
        this.audit = audit;
    }

    /** Étape 1 : l'agent crée le compte (inactif) ; le code de consentement part sur le téléphone du citoyen. */
    public EnrolementAssisteResponse enroler(RegisterRequest personne, UUID agentId) {
        Utilisateur compte = inscription.inscrireAssiste(personne, agentId);
        LocalDateTime expireLe = emettreCode(compte, agentId);
        audit.enregistrer("ENROLEMENT_ASSISTE_DEMANDE", "Utilisateur", compte.getId(), "SUCCESS");
        return enAttente(compte, expireLe);
    }

    /** Étape 2 : l'agent saisit le code que le citoyen lui a communiqué ; le compte s'active. */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public EnrolementAssisteResponse confirmer(UUID utilisateurId, String codeSaisi, UUID agentId, boolean administrateur) {
        Utilisateur compte = compteEnAttente(utilisateurId, agentId, administrateur);
        CodeConsentement code = codes.findFirstByUtilisateurIdAndUtiliseLeIsNullOrderByCreeLeDesc(utilisateurId)
                .orElseThrow(EnrolementAssisteService::codeInvalide);
        LocalDateTime maintenant = LocalDateTime.now();
        PolitiqueOtp.Etat etat = PolitiqueOtp.etat(code.getExpireLe(), code.getUtiliseLe(), code.getTentatives(),
                MAX_TENTATIVES, maintenant);
        // Toute tentative compte, avant la comparaison (essais en rafale impossibles).
        code.setTentatives(code.getTentatives() + 1);
        codes.save(code);
        if (etat != PolitiqueOtp.Etat.UTILISABLE || codeSaisi == null
                || !passwordEncoder.matches(codeSaisi.trim(), code.getCodeHash())) {
            throw codeInvalide();
        }
        code.setUtiliseLe(maintenant);
        codes.save(code);

        compte.setActif(true);
        compte.setConsentementRecueilliLe(maintenant);
        compte.setConditionsAccepteesLe(maintenant);
        if (compte.getTelephoneVerifieLe() == null) {
            compte.setTelephoneVerifieLe(maintenant);   // le code reçu prouve la possession du numéro
        }
        utilisateurs.save(compte);
        messagerie.mettreEnFile(TypeDestinataire.TELEPHONE, compte.getTelephone(),
                "MaliCompétences : votre compte est créé. Pour choisir votre mot de passe, utilisez « Mot de passe oublié » "
                        + "avec ce numéro.", "ENROLEMENT_CONFIRME", null);
        audit.enregistrer("ENROLEMENT_ASSISTE_CONSENTEMENT", "Utilisateur", compte.getId(), "SUCCESS");
        return new EnrolementAssisteResponse(compte.getId(), "ACTIF", masquer(compte.getTelephone()), null,
                "Consentement enregistré : le compte est actif. La personne choisit son mot de passe avec « Mot de passe oublié ».");
    }

    /** Nouveau code (une minute minimum entre deux envois) ; l'ancien n'est plus valable. */
    public EnrolementAssisteResponse renvoyer(UUID utilisateurId, UUID agentId, boolean administrateur) {
        Utilisateur compte = compteEnAttente(utilisateurId, agentId, administrateur);
        codes.findFirstByUtilisateurIdOrderByCreeLeDesc(utilisateurId)
                .filter(dernier -> dernier.getCreeLe().plusSeconds(DELAI_RENVOI_SECONDES).isAfter(LocalDateTime.now()))
                .ifPresent(dernier -> {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                            "Patientez une minute avant de renvoyer un code.");
                });
        return enAttente(compte, emettreCode(compte, agentId));
    }

    private Utilisateur compteEnAttente(UUID utilisateurId, UUID agentId, boolean administrateur) {
        Utilisateur compte = utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrôlement introuvable."));
        if (compte.getCreePar() == null) {
            throw new ResourceNotFoundException("Enrôlement introuvable.");
        }
        if (!administrateur && !compte.getCreePar().getId().equals(agentId)) {
            throw new AccessDeniedException("Seul l'agent qui a commencé l'enrôlement peut le poursuivre.");
        }
        if (compte.getConsentementRecueilliLe() != null) {
            throw new IllegalStateException("Le consentement a déjà été donné : le compte est actif.");
        }
        return compte;
    }

    private LocalDateTime emettreCode(Utilisateur compte, UUID agentId) {
        return emettreCodeConsentement(compte, agentId, EnrolementAssisteService::texteConsentement,
                java.time.Duration.ofMinutes(VALIDITE_MINUTES), "CONSENTEMENT");
    }

    /**
     * Émet un code de consentement (les précédents deviennent inutilisables) et l'envoie au citoyen.
     * Utilisé par l'enrôlement assisté (code saisi par l'agent) et l'import par cohorte (activation par le citoyen).
     *
     * @param auteurId compte à l'origine de l'enrôlement (agent ou organisation)
     * @param texte    message à partir du code en clair
     */
    public LocalDateTime emettreCodeConsentement(Utilisateur compte, UUID auteurId,
                                                 java.util.function.Function<String, String> texte,
                                                 java.time.Duration validite, String objet) {
        LocalDateTime maintenant = LocalDateTime.now();
        codes.invaliderTous(compte.getId(), maintenant);
        String code = String.format(Locale.ROOT, "%06d", HASARD.nextInt(1_000_000));
        CodeConsentement entite = new CodeConsentement();
        entite.setUtilisateurId(compte.getId());
        entite.setAgentId(auteurId);
        entite.setCodeHash(passwordEncoder.encode(code));
        entite.setCreeLe(maintenant);
        entite.setExpireLe(maintenant.plus(validite));
        codes.save(entite);
        messagerie.mettreEnFile(TypeDestinataire.TELEPHONE, compte.getTelephone(), texte.apply(code),
                objet, entite.getExpireLe());
        return entite.getExpireLe();
    }

    static String texteConsentement(String code) {
        return "MaliCompétences : un agent souhaite créer votre compte. Si vous êtes d'accord, donnez-lui ce code : "
                + code + " (valable " + VALIDITE_MINUTES + " minutes). Sinon, ignorez ce message.";
    }

    private static EnrolementAssisteResponse enAttente(Utilisateur compte, LocalDateTime expireLe) {
        return new EnrolementAssisteResponse(compte.getId(), "EN_ATTENTE_CONSENTEMENT", masquer(compte.getTelephone()),
                expireLe, "Code de consentement envoyé au " + masquer(compte.getTelephone())
                + ". Demandez-le à la personne et saisissez-le pour activer son compte.");
    }

    /** +22370123456 → +223••••••56 */
    static String masquer(String telephone) {
        if (telephone == null || telephone.length() < 6) return "••";
        return telephone.substring(0, 4) + "•".repeat(telephone.length() - 6) + telephone.substring(telephone.length() - 2);
    }

    private static IllegalArgumentException codeInvalide() {
        return new IllegalArgumentException("Code de consentement incorrect ou expiré");
    }
}
