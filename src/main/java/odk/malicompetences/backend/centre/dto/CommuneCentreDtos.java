package odk.malicompetences.backend.centre.dto;

import java.util.UUID;

/** Commune d'un centre (centres proches proposés aux citoyens). */
public final class CommuneCentreDtos {

    private CommuneCentreDtos() {
    }

    public record CommuneCentreRequest(UUID communeId) {}

    public record CommuneCentreResponse(UUID communeId, String communeNom, String regionNom) {}
}
