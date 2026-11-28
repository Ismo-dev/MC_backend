package odk.malicompetences.backend.notification.repository;

import odk.malicompetences.backend.notification.entity.NotificationDestinataire;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.Optional;

public interface NotificationDestinataireRepository
        extends JpaRepository<NotificationDestinataire, UUID> {

    Optional<NotificationDestinataire> findByIdAndUtilisateurId(
            UUID id,
            UUID utilisateurId
    );

    /** Notifications d'un utilisateur, les plus récentes d'abord. */
    List<NotificationDestinataire> findByUtilisateurIdOrderByDateReceptionDesc(UUID utilisateurId);

    /** Notifications non lues d'un utilisateur, les plus récentes d'abord. */
    List<NotificationDestinataire> findByUtilisateurIdAndLuFalseOrderByDateReceptionDesc(UUID utilisateurId);
}
