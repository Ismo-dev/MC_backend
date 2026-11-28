package odk.malicompetences.backend.utilisateur.dto;

public record PreferencesUtilisateurRequest(
        boolean lowDataMode,
        boolean notificationsEnabled
) {
}
