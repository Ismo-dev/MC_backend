package odk.malicompetences.backend.cohorte.dto;

import odk.malicompetences.backend.competence.entity.NiveauCompetence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Échanges de l'import par cohortes (cahier des charges v2.0, cohort:bulk_import). */
public final class CohorteDtos {

    private CohorteDtos() {
    }

    /** Ligne lue dans le fichier (numéro de ligne tel que vu dans le tableur, en-tête = ligne 1). */
    public record LigneCohorte(int ligne, String telephone, String nom, String prenom, String email, String niveau) {
    }

    /** Paramètres de la cohorte saisis avec le fichier. */
    public record ParametresCohorte(UUID competenceId, String intitule, NiveauCompetence niveau,
                                    LocalDate dateFormation, LocalDate dateExpiration) {
    }

    public record ErreurLigne(int ligne, String message) {
    }

    /**
     * Compte rendu d'import. En simulation, rien n'est enregistré : {@code importes} et {@code nouveauxComptes}
     * indiquent ce qui serait fait.
     */
    public record RapportImport(UUID cohorteId, boolean simulation, int lignes, int importes, int nouveauxComptes,
                                List<ErreurLigne> erreurs) {
    }

    public record CohorteResponse(UUID id, UUID organisationId, String organisationNom, UUID competenceId,
                                  String competenceNom, String intitule, NiveauCompetence niveau,
                                  LocalDate dateFormation, LocalDate dateExpiration, LocalDateTime importeeLe,
                                  int lignes, int importes, int nouveauxComptes, int erreurs) {
    }

    /** {@code compteActif} faux : la personne n'a pas encore activé son compte avec son code de consentement. */
    public record MembreResponse(UUID citoyenId, String nom, String prenom, String telephoneMasque, int ligne,
                                 boolean nouveauCompte, boolean compteActif, UUID validationId) {
    }
}
