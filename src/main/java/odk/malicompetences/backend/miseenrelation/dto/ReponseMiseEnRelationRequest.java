package odk.malicompetences.backend.miseenrelation.dto;

import odk.malicompetences.backend.miseenrelation.entity.StatutContact;

import jakarta.validation.constraints.NotNull;

/** Réponse du citoyen à une demande : ACCEPTEE ou REFUSEE. */
public record ReponseMiseEnRelationRequest(@NotNull StatutContact statut) {
}
