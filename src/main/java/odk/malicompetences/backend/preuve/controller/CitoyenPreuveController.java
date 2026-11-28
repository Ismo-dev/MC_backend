package odk.malicompetences.backend.preuve.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;

import odk.malicompetences.backend.preuve.dto.CitoyenPreuveResponse;
import odk.malicompetences.backend.preuve.service.PreuveService;
import odk.malicompetences.backend.preuve.entity.TypePreuve;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@PreAuthorize("hasRole('CITOYEN')")
public class CitoyenPreuveController {

    private final PreuveService preuveService;

    public CitoyenPreuveController(PreuveService preuveService) {
        this.preuveService = preuveService;
    }

    @GetMapping("/api/v1/citoyens/me/preuves")
    public List<CitoyenPreuveResponse> listerMesPreuves(
            @UtilisateurConnecte UUID moi
    ) {
        return preuveService.listerMesPreuves(moi);
    }

    @GetMapping("/api/v1/citoyens/me/citoyen-competences/{citoyenCompetenceId}/preuves")
    public List<CitoyenPreuveResponse> listerParCompetence(
            @PathVariable UUID citoyenCompetenceId
    ) {
        return preuveService.listerPourCompetenceCitoyen(citoyenCompetenceId);
    }

    @PostMapping(
            path = "/api/v1/citoyens/me/citoyen-competences/{citoyenCompetenceId}/preuves",
            consumes = "multipart/form-data"
    )
    @ResponseStatus(HttpStatus.CREATED)
    public CitoyenPreuveResponse ajouterFichier(
            @PathVariable UUID citoyenCompetenceId,
            @RequestParam("type") TypePreuve type,
            @RequestPart("fichier") MultipartFile fichier
    ) {
        return preuveService.creerPreuveFichier(citoyenCompetenceId, type, fichier);
    }

    @GetMapping("/api/v1/preuves/{id}")
    public CitoyenPreuveResponse trouverParId(@PathVariable UUID id) {
        return preuveService.trouverPourCitoyen(id);
    }
}
