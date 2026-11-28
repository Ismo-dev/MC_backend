package odk.malicompetences.backend.competence.dto;

import odk.malicompetences.backend.competence.entity.BrancheActivite;

import java.util.UUID;

/** Secteur d'activité tel qu'exposé en lecture publique. */
public record SecteurActiviteResume(UUID id, String nom, String description) {
}
