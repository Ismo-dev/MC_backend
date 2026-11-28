package odk.malicompetences.backend.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Échanges de l'API d'administration des permissions (cahier des charges v2.0, §3). */
public final class PermissionDtos {

    private PermissionDtos() {
    }

    /** Entrée du catalogue : code officiel et possibilité de la déléguer manuellement. */
    public record PermissionCatalogue(String code, boolean delegable) {
    }

    public record AccorderPermissionRequest(
            @NotBlank(message = "La permission est obligatoire") String permission,
            UUID organisationId,
            UUID centreId,
            @Size(max = 500, message = "Le motif ne doit pas dépasser 500 caractères") String motif
    ) {
    }

    public record PermissionAccordeeResponse(UUID id, String permission, UUID organisationId, UUID centreId,
                                             String motif, UUID accordeeParId, LocalDateTime accordeeLe,
                                             UUID revoqueeParId, LocalDateTime revoqueeLe, boolean active) {
    }

    /** Permissions en vigueur (codes officiels) + historique des délégations du compte. */
    public record PermissionsUtilisateurResponse(UUID utilisateurId, List<String> effectives,
                                                 List<PermissionAccordeeResponse> delegations) {
    }
}
