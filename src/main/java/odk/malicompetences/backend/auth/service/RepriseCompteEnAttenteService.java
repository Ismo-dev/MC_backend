package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.auth.dto.InscriptionResponse;
import odk.malicompetences.backend.auth.dto.RegisterRequest;
import odk.malicompetences.backend.auth.entity.CanalVerification;
import odk.malicompetences.backend.auth.repository.CodeConsentementRepository;
import odk.malicompetences.backend.common.validation.NumeroTelephone;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Décision D8 (option B) : un compte créé par un agent (enrôlement assisté) ou par une organisation (cohorte) et
 * jamais activé ne bloque pas le numéro. Quand la personne s'inscrit elle-même avec ce numéro, aucun nouveau compte
 * n'est créé : un code de consentement part sur le téléphone, et la saisie de ce code avec un mot de passe
 * ({@code POST /api/v1/auth/activation}) active le compte en attente, certifications comprises. Le code reçu prouve
 * la possession du numéro et vaut consentement.
 */
@Service
@Transactional
public class RepriseCompteEnAttenteService {

    static final Duration VALIDITE = Duration.ofMinutes(EnrolementAssisteService.VALIDITE_MINUTES);

    private final UtilisateurRepository utilisateurs;
    private final CodeConsentementRepository codes;
    private final EnrolementAssisteService consentement;
    private final AuditLogService audit;

    public RepriseCompteEnAttenteService(UtilisateurRepository utilisateurs, CodeConsentementRepository codes,
                                         EnrolementAssisteService consentement, AuditLogService audit) {
        this.utilisateurs = utilisateurs;
        this.codes = codes;
        this.consentement = consentement;
        this.audit = audit;
    }

    /**
     * Si l'inscription porte sur le numéro d'un compte citoyen en attente de consentement, émet le code de reprise
     * et renvoie la réponse d'inscription ; sinon renvoie vide (inscription normale).
     */
    public Optional<InscriptionResponse> tenter(RegisterRequest request) {
        if (request.role() != null && request.role() != Role.CITOYEN) {
            return Optional.empty();
        }
        if (!Boolean.TRUE.equals(request.conditionsAcceptees())) {
            return Optional.empty(); // l'inscription normale renverra l'erreur habituelle
        }
        String telephone = NumeroTelephone.normaliser(request.telephone());
        return utilisateurs.findByTelephone(telephone)
                .filter(RepriseCompteEnAttenteService::enAttente)
                .map(this::emettre);
    }

    /** Compte créé pour quelqu'un (agent ou organisation), jamais activé ni consenti. */
    static boolean enAttente(Utilisateur compte) {
        return compte.getRole() == Role.CITOYEN && !compte.isActif() && compte.getCreePar() != null
                && compte.getConsentementRecueilliLe() == null;
    }

    private InscriptionResponse emettre(Utilisateur compte) {
        boolean recent = codes.findFirstByUtilisateurIdOrderByCreeLeDesc(compte.getId())
                .filter(dernier -> dernier.getUtiliseLe() == null)
                .filter(dernier -> dernier.getCreeLe().plusSeconds(EnrolementAssisteService.DELAI_RENVOI_SECONDES)
                        .isAfter(LocalDateTime.now()))
                .isPresent();
        if (!recent) { // anti-rafale : un seul code par minute, réponse identique
            consentement.emettreCodeConsentement(compte, compte.getCreePar().getId(),
                    RepriseCompteEnAttenteService::texte, VALIDITE, "REPRISE_COMPTE");
            audit.enregistrer("REPRISE_COMPTE_DEMANDEE", "Utilisateur", compte.getId(), "SUCCESS");
        }
        return new InscriptionResponse(compte.getId(), true, List.of(CanalVerification.TELEPHONE), true);
    }

    static String texte(String code) {
        return "MaliCompétences : un compte a été préparé pour vous. Pour l'activer, saisissez ce code dans "
                + "« Activer mon compte » : " + code + " (valable " + EnrolementAssisteService.VALIDITE_MINUTES
                + " minutes). Si vous n'avez rien demandé, ignorez ce message.";
    }
}
