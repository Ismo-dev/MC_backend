package odk.malicompetences.backend.citoyen.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Droit d'accès et d'effacement (conformité APDP, cahier des charges v2.0, §5). */
public final class DonneesPersonnellesDtos {

    private DonneesPersonnellesDtos() {
    }

    /** Tout ce que la plateforme détient sur le citoyen, en un seul document. */
    public record ExportDonnees(LocalDateTime exporteLe, Compte compte, CitoyenResponse profil,
                                List<?> competences, List<?> journalValidations, List<?> validations,
                                List<?> experiences, List<?> preuves, List<?> portfolio, List<?> candidatures,
                                List<?> demandesMiseEnRelationRecues, List<?> consultationsDuProfil,
                                List<?> notifications, List<String> permissions) {
    }

    public record Compte(UUID id, String telephone, String email, String role, LocalDateTime creeLe,
                         LocalDateTime telephoneVerifieLe, LocalDateTime emailVerifieLe,
                         LocalDateTime conditionsAccepteesLe, LocalDateTime consentementRecueilliLe,
                         UUID creeParId) {
    }

    /** Effacement : confirmation par le mot de passe (un jeton volé ne suffit pas). */
    public record SuppressionCompteRequest(@NotBlank(message = "Le mot de passe est obligatoire") String motDePasse) {
    }

    public record Candidature(UUID opportuniteId, String opportunite, String statut, LocalDateTime date, String message) {
    }

    public static Map<String, Object> consultation(UUID par, LocalDateTime le) {
        return Map.of("consulteParId", par, "le", le);
    }
}
