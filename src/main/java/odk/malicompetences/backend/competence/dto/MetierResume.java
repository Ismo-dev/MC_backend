package odk.malicompetences.backend.competence.dto;

import odk.malicompetences.backend.competence.entity.Metier;

import java.util.UUID;

/** Métier tel qu'exposé en lecture publique, avec son secteur. */
public record MetierResume(UUID id, UUID secteurId, String secteurNom, String nom, String description) {
}
