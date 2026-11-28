package odk.malicompetences.backend.auth.repository;

import odk.malicompetences.backend.auth.entity.ResetPasswordToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ResetPasswordTokenRepository extends JpaRepository<ResetPasswordToken, UUID> {

    Optional<ResetPasswordToken> findFirstByUtilisateurIdAndUtiliseFalseOrderByDateCreationDesc(UUID utilisateurId);

    /** Invalide les anciens codes avant d'en émettre un nouveau. */
    @Modifying
    @Query("update ResetPasswordToken t set t.utilise = true where t.utilisateurId = :id and t.utilise = false")
    int invaliderTous(@Param("id") UUID utilisateurId);

    /** Nombre de codes demandés depuis une date (limite d'envois par compte). */
    long countByUtilisateurIdAndDateCreationAfter(UUID utilisateurId, LocalDateTime depuis);

    /** Dernier code émis pour le compte, utilisé ou non (délai minimal entre deux envois). */
    Optional<ResetPasswordToken> findFirstByUtilisateurIdOrderByDateCreationDesc(UUID utilisateurId);
}
