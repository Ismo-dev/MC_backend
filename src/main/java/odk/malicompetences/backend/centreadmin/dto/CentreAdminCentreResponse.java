package odk.malicompetences.backend.centreadmin.dto;
import java.util.UUID;
public record CentreAdminCentreResponse(UUID id, String nom, String description, String adresse, String telephone) {
}
