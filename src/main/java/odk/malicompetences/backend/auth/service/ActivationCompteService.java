package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.auth.dto.ActivationCompteRequest;
import odk.malicompetences.backend.auth.entity.CodeConsentement;
import odk.malicompetences.backend.auth.repository.CodeConsentementRepository;
import odk.malicompetences.backend.common.otp.PolitiqueOtp;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * « Activer mon compte » : un citoyen dont le compte a été créé par une organisation (import par cohorte)
 * donne son consentement en saisissant le code reçu par WhatsApp/SMS et choisit son mot de passe.
 * Réponse identique quelle que soit la raison d'un refus (pas d'information sur l'existence du compte).
 */
@Service
@Transactional
public class ActivationCompteService {

    static final int MAX_TENTATIVES = 5;

    private final UtilisateurRepository utilisateurs;
    private final CodeConsentementRepository codes;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService audit;

    public ActivationCompteService(UtilisateurRepository utilisateurs, CodeConsentementRepository codes,
                                   PasswordEncoder passwordEncoder, AuditLogService audit) {
        this.utilisateurs = utilisateurs;
        this.codes = codes;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public Utilisateur activer(ActivationCompteRequest request) {
        Utilisateur compte = AuthIdentifiant.chercher(utilisateurs, request.identifiant())
                .filter(u -> !u.isActif() && u.getCreePar() != null && u.getConsentementRecueilliLe() == null)
                .orElseThrow(ActivationCompteService::refus);
        CodeConsentement code = codes.findFirstByUtilisateurIdAndUtiliseLeIsNullOrderByCreeLeDesc(compte.getId())
                .orElseThrow(ActivationCompteService::refus);
        LocalDateTime maintenant = LocalDateTime.now();
        PolitiqueOtp.Etat etat = PolitiqueOtp.etat(code.getExpireLe(), code.getUtiliseLe(), code.getTentatives(),
                MAX_TENTATIVES, maintenant);
        code.setTentatives(code.getTentatives() + 1);
        codes.save(code);
        if (etat != PolitiqueOtp.Etat.UTILISABLE || !passwordEncoder.matches(request.code().trim(), code.getCodeHash())) {
            throw refus();
        }
        code.setUtiliseLe(maintenant);
        codes.save(code);

        compte.setPasswordHash(passwordEncoder.encode(request.motDePasse()));
        compte.setActif(true);
        compte.setConsentementRecueilliLe(maintenant);
        compte.setConditionsAccepteesLe(maintenant);
        if (compte.getTelephoneVerifieLe() == null) {
            compte.setTelephoneVerifieLe(maintenant);
        }
        Utilisateur active = utilisateurs.save(compte);
        audit.enregistrer("COMPTE_ACTIVE_PAR_CONSENTEMENT", "Utilisateur", active.getId(), "SUCCESS");
        return active;
    }

    private static IllegalArgumentException refus() {
        return new IllegalArgumentException("Numéro ou code incorrect, ou code expiré.");
    }
}
