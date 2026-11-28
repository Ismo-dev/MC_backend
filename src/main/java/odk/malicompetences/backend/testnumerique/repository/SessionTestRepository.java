package odk.malicompetences.backend.testnumerique.repository;

import odk.malicompetences.backend.testnumerique.entity.SessionTest;
import odk.malicompetences.backend.testnumerique.entity.StatutSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SessionTestRepository extends JpaRepository<SessionTest, UUID> {

    /** Session en cours d'un citoyen pour un test (au plus une). */
    Optional<SessionTest> findFirstByCitoyenIdAndTestIdAndStatutOrderByDebutDesc(UUID citoyenId, UUID testId, StatutSession statut);

    /** Dernière session terminée (remise ou expirée) : base du délai avant une nouvelle tentative. */
    Optional<SessionTest> findFirstByCitoyenIdAndTestIdAndStatutInOrderByDebutDesc(UUID citoyenId, UUID testId,
                                                                                java.util.Collection<StatutSession> statuts);
}
