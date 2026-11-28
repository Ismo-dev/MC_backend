package odk.malicompetences.backend.auth.dto;

import odk.malicompetences.backend.auth.entity.CanalVerification;

import java.util.List;
import java.util.UUID;

/**
 * Réponse d'inscription : le compte est créé mais bloqué. Aucune session n'est ouverte
 * avant la vérification d'au moins un des contacts listés dans {@code canaux}.
 * <p>
 * {@code compteEnAttente} vaut {@code true} quand le numéro appartenait déjà à un compte créé par un agent ou une
 * organisation et jamais activé (décision D8) : aucun compte n'est créé, un code part sur le téléphone et
 * l'inscription se termine par {@code POST /api/v1/auth/activation} (numéro, code, mot de passe). Le compte en
 * attente est repris avec ses certifications.
 */
public record InscriptionResponse(
        UUID utilisateurId,
        boolean verificationRequise,
        List<CanalVerification> canaux,
        boolean compteEnAttente
) {
    public InscriptionResponse(UUID utilisateurId, boolean verificationRequise, List<CanalVerification> canaux) {
        this(utilisateurId, verificationRequise, canaux, false);
    }
}
