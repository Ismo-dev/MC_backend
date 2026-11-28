package odk.malicompetences.backend.notification.repository;

import odk.malicompetences.backend.notification.entity.Notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {
}