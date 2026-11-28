package odk.malicompetences.backend.talent.controller;

import odk.malicompetences.backend.common.security.UtilisateurConnecte;
import odk.malicompetences.backend.common.security.AdministrateurConnecte;

import odk.malicompetences.backend.talent.dto.TalentMatchingResponse;
import odk.malicompetences.backend.talent.service.TalentRechercheService;


import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@PreAuthorize("hasAuthority('need:create_manage')")
@RequestMapping("/api/v1/matching")
public class TalentMatchingController {

    private final TalentRechercheService service;

    public TalentMatchingController(TalentRechercheService service) {
        this.service = service;
    }

    @GetMapping("/besoins/{besoinId}")
    public List<TalentMatchingResponse> correspondances(
            @PathVariable UUID besoinId,
            @UtilisateurConnecte UUID moi, @AdministrateurConnecte boolean administrateur
    ) {
        return service.correspondances(besoinId, moi, administrateur);
    }
}
