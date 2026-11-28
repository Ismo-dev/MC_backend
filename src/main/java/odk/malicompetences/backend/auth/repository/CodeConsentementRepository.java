package odk.malicompetences.backend.auth.repository;

import odk.malicompetences.backend.auth.entity.CodeConsentement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface CodeConsentementRepository extends JpaRepository<CodeConsentement, UUID> {

    Optional<CodeConsentement> findFirstByUtilisateurIdAndUtiliseLeIsNullOrderByCreeLeDesc(UUID utilisateurId);

    Optional<CodeConsentement> findFirstByUtilisateurIdOrderByCreeLeDesc(UUID utilisateurId);

    /** Un nouveau code rend les précédents inutilisables. */
    @Modifying
    @Query("update CodeConsentement c set c.utiliseLe = :le where c.utilisateurId = :id and c.utiliseLe is null")
    int invaliderTous(@Param("id") UUID utilisateurId, @Param("le") LocalDateTime le);
}
