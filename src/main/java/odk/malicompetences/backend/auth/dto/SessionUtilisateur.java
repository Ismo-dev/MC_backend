package odk.malicompetences.backend.auth.dto;

import java.util.List;
import java.util.UUID;

/** {@code permissions} : codes officiels des permissions atomiques en vigueur (ex. « need:create_manage »). */
public record SessionUtilisateur(UUID id, String role, boolean actif, List<String> permissions) {}
