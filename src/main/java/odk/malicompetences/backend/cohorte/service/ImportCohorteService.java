package odk.malicompetences.backend.cohorte.service;

import odk.malicompetences.backend.cohorte.dto.CohorteDtos.ParametresCohorte;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.auth.dto.RegisterRequest;
import odk.malicompetences.backend.auth.service.EnrolementAssisteService;
import odk.malicompetences.backend.auth.service.InscriptionService;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.ErreurLigne;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.LigneCohorte;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.RapportImport;
import odk.malicompetences.backend.cohorte.entity.Cohorte;
import odk.malicompetences.backend.cohorte.entity.CohorteMembre;
import odk.malicompetences.backend.cohorte.repository.CohorteMembreRepository;
import odk.malicompetences.backend.cohorte.repository.CohorteRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.validation.NumeroTelephone;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.repository.CompetenceRepository;
import odk.malicompetences.backend.competence.service.CycleCompetence;
import odk.malicompetences.backend.messagerie.entity.TypeDestinataire;
import odk.malicompetences.backend.messagerie.service.MessagerieService;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.validation.entity.ActionJournal;
import odk.malicompetences.backend.validation.entity.StatutValidation;
import odk.malicompetences.backend.validation.entity.TypeValidation;
import odk.malicompetences.backend.validation.entity.Validation;
import odk.malicompetences.backend.validation.repository.ValidationRepository;
import odk.malicompetences.backend.validation.service.JournalValidationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Import par cohortes (cahier des charges v2.0, cohort:bulk_import et §4.3 « importation via une cohorte certifiée
 * par une organisation accréditée ») : chaque membre reçoit la compétence validée avec le statut
 * « Certifié par Organisation ».
 * <ul>
 *   <li>Toutes les lignes sont contrôlées d'abord ; une ligne invalide est signalée et n'est pas importée.</li>
 *   <li>Personne déjà inscrite : la compétence passe VALIDEE (méthode COHORTE, tracée) ; elle en est informée.</li>
 *   <li>Personne inconnue : compte créé INACTIF ; elle l'active elle-même avec le code de consentement reçu
 *       (« Activer mon compte »). Tant qu'elle n'a pas consenti, son profil n'est visible de personne.</li>
 * </ul>
 */
@Service
@Transactional
public class ImportCohorteService {

    static final Duration VALIDITE_CODE_ACTIVATION = Duration.ofDays(7);

    private final LecteurFichierCohorte lecteur;
    private final OrganisationRepository organisations;
    private final CompetenceRepository competences;
    private final UtilisateurRepository utilisateurs;
    private final CitoyenRepository citoyens;
    private final CitoyenCompetenceRepository citoyenCompetences;
    private final ValidationRepository validations;
    private final CohorteRepository cohortes;
    private final CohorteMembreRepository membres;
    private final InscriptionService inscription;
    private final EnrolementAssisteService consentement;
    private final JournalValidationService journal;
    private final MessagerieService messagerie;
    private final AuditLogService audit;

    public ImportCohorteService(LecteurFichierCohorte lecteur, OrganisationRepository organisations,
                                CompetenceRepository competences, UtilisateurRepository utilisateurs,
                                CitoyenRepository citoyens, CitoyenCompetenceRepository citoyenCompetences,
                                ValidationRepository validations, CohorteRepository cohortes,
                                CohorteMembreRepository membres, InscriptionService inscription,
                                EnrolementAssisteService consentement, JournalValidationService journal,
                                MessagerieService messagerie, AuditLogService audit) {
        this.lecteur = lecteur;
        this.organisations = organisations;
        this.competences = competences;
        this.utilisateurs = utilisateurs;
        this.citoyens = citoyens;
        this.citoyenCompetences = citoyenCompetences;
        this.validations = validations;
        this.cohortes = cohortes;
        this.membres = membres;
        this.inscription = inscription;
        this.consentement = consentement;
        this.journal = journal;
        this.messagerie = messagerie;
        this.audit = audit;
    }

    /** Ligne contrôlée, prête à importer. */
    record LigneValide(LigneCohorte source, String telephone, String email, NiveauCompetence niveau,
                       Utilisateur compteExistant) {
    }

    public RapportImport importer(UUID organisationId, ParametresCohorte p, String nomFichier, InputStream fichier,
                                  boolean simulation) {
        Organisation organisation = organisations.findById(organisationId)
                .filter(o -> o.getStatut() == StatutOrganisation.APPROUVEE)
                .orElseThrow(() -> new AccessDeniedException("Seule une organisation accréditée peut importer une cohorte."));
        verifierParametres(p);
        Competence competence = competences.findById(p.competenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Compétence introuvable."));

        List<LigneCohorte> lignes = lecteur.lire(nomFichier, fichier);
        List<ErreurLigne> erreurs = new ArrayList<>();
        List<LigneValide> valides = controler(lignes, p, competence, erreurs);
        int nouveaux = (int) valides.stream().filter(v -> v.compteExistant() == null).count();
        if (simulation) {
            return new RapportImport(null, true, lignes.size(), valides.size(), nouveaux, erreurs);
        }

        Cohorte cohorte = new Cohorte();
        cohorte.setOrganisation(organisation);
        cohorte.setCompetence(competence);
        cohorte.setIntitule(p.intitule().trim());
        cohorte.setNiveau(p.niveau());
        cohorte.setDateFormation(p.dateFormation());
        cohorte.setDateExpiration(p.dateExpiration());
        cohorte.setImporteeParId(organisationId);
        cohorte.setImporteeLe(LocalDateTime.now());
        cohorte.setNombreLignes(lignes.size());
        cohorte.setNombreImportes(valides.size());
        cohorte.setNombreNouveauxComptes(nouveaux);
        cohorte.setNombreErreurs(erreurs.size());
        cohorte = cohortes.save(cohorte);

        Utilisateur certificateur = organisation.getUtilisateur();
        for (LigneValide ligne : valides) {
            certifier(cohorte, ligne, certificateur);
        }
        audit.enregistrer("COHORTE_IMPORTEE", "Cohorte", cohorte.getId(), "SUCCESS");
        return new RapportImport(cohorte.getId(), false, lignes.size(), valides.size(), nouveaux, erreurs);
    }

    private static void verifierParametres(ParametresCohorte p) {
        if (p.competenceId() == null) throw new IllegalArgumentException("La compétence certifiée est obligatoire.");
        if (p.intitule() == null || p.intitule().isBlank()) throw new IllegalArgumentException("L'intitulé de la cohorte est obligatoire.");
        if (p.intitule().length() > 200) throw new IllegalArgumentException("L'intitulé ne doit pas dépasser 200 caractères.");
        if (p.niveau() == null) throw new IllegalArgumentException("Le niveau certifié est obligatoire.");
        if (p.dateFormation() != null && p.dateFormation().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date de formation ne peut pas être dans le futur.");
        }
        if (p.dateExpiration() != null && !p.dateExpiration().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fin de validité doit être dans le futur.");
        }
    }

    /** Contrôle chaque ligne ; les erreurs sont rapportées avec leur numéro de ligne. */
    private List<LigneValide> controler(List<LigneCohorte> lignes, ParametresCohorte p, Competence competence,
                                        List<ErreurLigne> erreurs) {
        List<LigneValide> valides = new ArrayList<>();
        Set<String> telephonesVus = new HashSet<>();
        Set<String> emailsVus = new HashSet<>();
        for (LigneCohorte l : lignes) {
            try {
                valides.add(controlerLigne(l, p, competence, telephonesVus, emailsVus));
            } catch (IllegalArgumentException e) {
                erreurs.add(new ErreurLigne(l.ligne(), e.getMessage()));
            }
        }
        return valides;
    }

    private LigneValide controlerLigne(LigneCohorte l, ParametresCohorte p, Competence competence,
                                       Set<String> telephonesVus, Set<String> emailsVus) {
        if (l.telephone().isBlank()) throw new IllegalArgumentException("Téléphone manquant.");
        String telephone;
        try {
            telephone = NumeroTelephone.normaliser(l.telephone());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Téléphone invalide : « " + l.telephone() + " ».");
        }
        if (!telephonesVus.add(telephone)) throw new IllegalArgumentException("Numéro en double dans le fichier.");
        NiveauCompetence niveau = l.niveau().isBlank() ? p.niveau() : niveau(l.niveau());
        String email = l.email().isBlank() ? null : l.email().trim().toLowerCase(Locale.ROOT);

        Utilisateur existant = utilisateurs.findByTelephone(telephone).orElse(null);
        if (existant != null) {
            Citoyen citoyen = citoyens.findById(existant.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Ce numéro appartient à un compte qui n'est pas un citoyen."));
            citoyenCompetences.findByCitoyenIdAndCompetenceId(citoyen.getId(), competence.getId())
                    .filter(cc -> cc.getEtat() == EtatCompetence.VALIDEE)
                    .ifPresent(cc -> {
                        throw new IllegalArgumentException("Compétence déjà validée pour cette personne.");
                    });
            return new LigneValide(l, telephone, null, niveau, existant);
        }
        if (l.nom().isBlank() || l.prenom().isBlank()) throw new IllegalArgumentException("Nom et prénom obligatoires.");
        if (l.nom().length() > 100 || l.prenom().length() > 100) throw new IllegalArgumentException("Nom ou prénom trop long (100 caractères).");
        if (email != null) {
            if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") || email.length() > 255) {
                throw new IllegalArgumentException("Email invalide : « " + l.email() + " ».");
            }
            if (!emailsVus.add(email) || utilisateurs.existsByEmail(email)) {
                throw new IllegalArgumentException("Email déjà utilisé : « " + email + " ».");
            }
        }
        return new LigneValide(l, telephone, email, niveau, null);
    }

    private void certifier(Cohorte cohorte, LigneValide ligne, Utilisateur certificateur) {
        boolean nouveau = ligne.compteExistant() == null;
        Utilisateur compte = nouveau
                ? inscription.inscrireAssiste(new RegisterRequest(ligne.telephone(), ligne.email(), null, Role.CITOYEN,
                ligne.source().nom().trim(), ligne.source().prenom().trim(), null, null, null, null, null, null,
                Boolean.TRUE), certificateur.getId())
                : ligne.compteExistant();
        Citoyen citoyen = citoyens.findById(compte.getId())
                .orElseThrow(() -> new IllegalStateException("Profil citoyen introuvable."));
        String motif = "Cohorte « " + cohorte.getIntitule() + " » certifiée par " + cohorte.getOrganisation().getNom();

        CitoyenCompetence cc = citoyenCompetences.findByCitoyenIdAndCompetenceId(citoyen.getId(), cohorte.getCompetence().getId())
                .orElse(null);
        if (cc == null) {
            cc = new CitoyenCompetence();
            cc.setCitoyen(citoyen);
            cc.setCompetence(cohorte.getCompetence());
            cc.setNiveau(ligne.niveau());
            cc.setDateDeclaration(LocalDateTime.now());
            CycleCompetence.declarer(cc);
            cc = citoyenCompetences.save(cc);
            journal.tracer(cc, null, ActionJournal.DECLARATION, "COHORTE", motif, null);
        }

        LocalDateTime maintenant = LocalDateTime.now();
        Validation validation = new Validation();
        validation.setCitoyenCompetence(cc);
        validation.setValideePar(certificateur);
        validation.setType(TypeValidation.COHORTE);
        validation.setStatut(StatutValidation.APPROUVEE);
        validation.setDateDemande(maintenant);
        validation.setDateValidation(maintenant);
        validation.setNiveauValide(ligne.niveau());
        validation.setDateExpiration(cohorte.getDateExpiration());
        validation.setCommentaire(motif);
        validation = validations.save(validation);

        // La certification de l'organisation vaut vérification aboutie : … → EN_COURS → VALIDEE.
        EtatCompetence avant = cc.getEtat();
        CycleCompetence.evaluationDemandee(cc);
        CycleCompetence.validee(cc);
        cc.setNiveauValide(ligne.niveau());
        cc.setValideeLe(maintenant);
        cc.setValideJusquau(cohorte.getDateExpiration());
        citoyenCompetences.save(cc);
        journal.tracer(cc, avant, ActionJournal.COHORTE, "COHORTE", motif, validation.getId());

        CohorteMembre membre = new CohorteMembre();
        membre.setCohorte(cohorte);
        membre.setCitoyen(citoyen);
        membre.setCitoyenCompetenceId(cc.getId());
        membre.setValidationId(validation.getId());
        membre.setLigne(ligne.source().ligne());
        membre.setNouveauCompte(nouveau);
        membres.save(membre);

        String organisation = cohorte.getOrganisation().getNom();
        String competence = cohorte.getCompetence().getNom();
        if (nouveau) {
            consentement.emettreCodeConsentement(compte, certificateur.getId(),
                    code -> texteActivation(organisation, competence, code), VALIDITE_CODE_ACTIVATION, "CONSENTEMENT_COHORTE");
        } else {
            messagerie.mettreEnFile(TypeDestinataire.TELEPHONE, compte.getTelephone(),
                    "MaliCompétences : " + organisation + " a certifié votre compétence « " + competence
                            + " ». Elle apparaît validée dans votre Passeport Compétences ; vous pouvez la contester "
                            + "depuis l'application si elle est inexacte.", "CERTIFICATION_COHORTE", null);
        }
    }

    /** Nouveau code d'activation pour un membre qui n'a pas encore activé son compte. */
    public void renvoyerCodeActivation(UUID cohorteId, UUID citoyenId, UUID organisationId, boolean administrateur) {
        Cohorte cohorte = cohorteAccessible(cohorteId, organisationId, administrateur);
        CohorteMembre membre = membres.findByCohorteIdAndCitoyenId(cohorteId, citoyenId)
                .orElseThrow(() -> new ResourceNotFoundException("Membre introuvable dans cette cohorte."));
        Utilisateur compte = membre.getCitoyen().getUtilisateur();
        if (!membre.isNouveauCompte() || compte.isActif() || compte.getConsentementRecueilliLe() != null) {
            throw new IllegalStateException("Ce compte est déjà actif.");
        }
        consentement.emettreCodeConsentement(compte, cohorte.getOrganisation().getId(),
                code -> texteActivation(cohorte.getOrganisation().getNom(), cohorte.getCompetence().getNom(), code),
                VALIDITE_CODE_ACTIVATION, "CONSENTEMENT_COHORTE");
    }

    /** L'organisation qui a importé la cohorte (ou l'administration nationale). Sinon : introuvable. */
    @Transactional(readOnly = true)
    public Cohorte cohorteAccessible(UUID cohorteId, UUID organisationId, boolean administrateur) {
        return cohortes.findById(cohorteId)
                .filter(c -> administrateur || c.getOrganisation().getId().equals(organisationId))
                .orElseThrow(() -> new ResourceNotFoundException("Cohorte introuvable."));
    }

    static String texteActivation(String organisation, String competence, String code) {
        return "MaliCompétences : " + organisation + " vous a inscrit et a certifié votre compétence « " + competence
                + " ». Pour accepter et activer votre compte, choisissez « Activer mon compte » dans l'application "
                + "avec votre numéro et le code " + code + " (valable 7 jours). Sinon, ignorez ce message.";
    }

    /** « DEBUTANT », « Débutant », « intermédiaire »… */
    static NiveauCompetence niveau(String saisie) {
        String cle = java.text.Normalizer.normalize(saisie, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .trim().toUpperCase(Locale.ROOT);
        try {
            return NiveauCompetence.valueOf(cle);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Niveau inconnu : « " + saisie + " » (DEBUTANT, INTERMEDIAIRE ou EXPERT).");
        }
    }
}
