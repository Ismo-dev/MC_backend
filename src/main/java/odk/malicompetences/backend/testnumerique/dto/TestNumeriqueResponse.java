package odk.malicompetences.backend.testnumerique.dto;

import odk.malicompetences.backend.testnumerique.entity.TestNumerique;

import java.util.UUID;

/** Test numérique tel que renvoyé par l'API (pas d'entité JPA : aucune relation « à la demande » à sérialiser). */
public record TestNumeriqueResponse(UUID id, UUID competenceId, String competenceNom,
                                    String titre, String description, boolean actif,
                                    int dureeMinutes, Integer nombreQuestions) {

}
