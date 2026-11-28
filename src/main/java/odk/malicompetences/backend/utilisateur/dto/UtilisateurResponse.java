package odk.malicompetences.backend.utilisateur.dto;

import odk.malicompetences.backend.utilisateur.entity.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public record UtilisateurResponse(
        UUID id,
        String telephone,
        String email,
        boolean actif,
        Role role,
        LocalDateTime dateCreation
) {}