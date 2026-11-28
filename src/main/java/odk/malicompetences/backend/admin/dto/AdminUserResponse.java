package odk.malicompetences.backend.admin.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record AdminUserResponse(
        UUID id, String email, String telephone, String role, boolean actif,
        LocalDateTime dateCreation
) {}
