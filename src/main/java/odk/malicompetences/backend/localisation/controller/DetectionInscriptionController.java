package odk.malicompetences.backend.localisation.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import odk.malicompetences.backend.localisation.dto.LocalisationDtos.CommuneDetectee;
import odk.malicompetences.backend.localisation.dto.LocalisationDtos.Position;
import odk.malicompetences.backend.localisation.service.DetectionCommuneService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Détection de la commune à l'inscription (public). */
@RestController
@RequestMapping("/api/v1/territoires/detection")
public class DetectionInscriptionController {

    private final DetectionCommuneService service;

    public DetectionInscriptionController(DetectionCommuneService service) {
        this.service = service;
    }

    @PostMapping
    public CommuneDetectee detecter(@Valid @RequestBody Position position, HttpServletRequest http) {
        return service.detecter(position, http.getRemoteAddr());
    }
}
