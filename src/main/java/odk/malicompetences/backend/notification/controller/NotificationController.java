package odk.malicompetences.backend.notification.controller;

import odk.malicompetences.backend.notification.dto.NotificationRequest;
import odk.malicompetences.backend.notification.dto.NotificationResponse;
import odk.malicompetences.backend.notification.service.NotificationService;


import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Créer / Envoyer une notification
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void creerNotification(@Valid @RequestBody NotificationRequest request) {
        notificationService.creerEtEnvoyerNotification(request);
    }

    // Récupérer les notifications d'un utilisateur
    @GetMapping("/utilisateur/{utilisateurId}")
    public List<NotificationResponse> recupererParUtilisateur(@PathVariable UUID utilisateurId) {
        return notificationService.notificationsDe(utilisateurId, false);
    }

    // Récupérer les notifications non lues d'un utilisateur
    @GetMapping("/utilisateur/{utilisateurId}/non-lues")
    public List<NotificationResponse> recupererNonLues(@PathVariable UUID utilisateurId) {
        return notificationService.notificationsDe(utilisateurId, true);
    }

    // Marquer une notification comme lue
    @PatchMapping("/{notificationDestinataireId}/marquer-lue")
    public NotificationResponse marquerCommeLue(@PathVariable UUID notificationDestinataireId) {
        return notificationService.marquerCommeLue(notificationDestinataireId);
    }
}
