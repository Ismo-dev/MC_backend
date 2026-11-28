package odk.malicompetences.backend.messagerie.repository;

import odk.malicompetences.backend.messagerie.entity.MessageSortant;
import odk.malicompetences.backend.messagerie.entity.StatutMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface MessageSortantRepository extends JpaRepository<MessageSortant, UUID> {

    /** Messages prêts à partir, les plus anciens d'abord (ordre d'arrivée). */
    List<MessageSortant> findByStatutAndProchaineTentativeLeLessThanEqualOrderByCreeLeAsc(
            StatutMessage statut, LocalDateTime maintenant, Pageable lot);

    /** Messages en attente devenus inutiles (code expiré). */
    List<MessageSortant> findByStatutAndExpireLeBefore(StatutMessage statut, LocalDateTime maintenant);

    /** Envois de la dernière minute : base de la limite de débit anti-ban. */
    long countByStatutAndEnvoyeLeAfter(StatutMessage statut, LocalDateTime depuis);
}
