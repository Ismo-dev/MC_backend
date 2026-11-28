package odk.malicompetences.backend.auth.controller;

import odk.malicompetences.backend.auth.dto.SessionUtilisateur;
import odk.malicompetences.backend.auth.service.SessionUtilisateurService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthMeController {

    private final SessionUtilisateurService service;

    public AuthMeController(SessionUtilisateurService service) {
        this.service = service;
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public SessionUtilisateur me() {
        return service.session();
    }
}
