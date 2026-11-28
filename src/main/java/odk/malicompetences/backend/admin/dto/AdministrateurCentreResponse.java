package odk.malicompetences.backend.admin.dto;

import java.util.UUID;

/** Rattachement d'un compte comme administrateur de centre (droit CENTRE_ADMIN). */
public record AdministrateurCentreResponse(UUID centreId, UUID administrateurId, String role) {}
