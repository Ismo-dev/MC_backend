package odk.malicompetences.backend.centreadmin.service;

import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.centreadmin.dto.CentreAdminCentreResponse;
import odk.malicompetences.backend.centreadmin.dto.CitoyenCandidatEvaluateurResponse;
import odk.malicompetences.backend.centreadmin.dto.DesignationEvaluateurCentreRequest;
import odk.malicompetences.backend.centreadmin.mapper.CentreAdminMapper;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.evaluateur.dto.DesignationEvaluateurRequest;
import odk.malicompetences.backend.evaluateur.dto.EvaluateurCentreResponse;
import odk.malicompetences.backend.evaluateur.dto.ModifierActivationEvaluateurRequest;
import odk.malicompetences.backend.evaluateur.service.EvaluateurService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Espace de l'administrateur de centre : son centre et ses évaluateurs. */
@Service
@Transactional
public class CentreAdminEspaceService {

    private final CentreRepository centres;
    private final CitoyenRepository citoyens;
    private final EvaluateurService evaluateurs;
    private final CentreAdminMapper mapper;

    public CentreAdminEspaceService(CentreRepository centres, CitoyenRepository citoyens, EvaluateurService evaluateurs,
                                    CentreAdminMapper mapper) {
        this.centres = centres;
        this.citoyens = citoyens;
        this.evaluateurs = evaluateurs;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public CentreAdminCentreResponse monCentre() {
        return mapper.centre(monCentreEntite());
    }

    /** Citoyens pouvant être désignés évaluateurs. */
    @Transactional(readOnly = true)
    public List<CitoyenCandidatEvaluateurResponse> candidats() {
        monCentreEntite();
        return citoyens.findAll().stream().map(mapper::candidat).toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluateurCentreResponse> evaluateurs() {
        return evaluateurs.listerPourCentre(monCentreEntite().getId(), moi().toString());
    }

    public EvaluateurCentreResponse designer(DesignationEvaluateurCentreRequest request) {
        Centre c = monCentreEntite();
        return evaluateurs.designer(new DesignationEvaluateurRequest(request.citoyenId(), c.getId(), request.specialite()),
                moi().toString());
    }

    public EvaluateurCentreResponse modifierActivation(UUID citoyenId, ModifierActivationEvaluateurRequest request) {
        return evaluateurs.modifierActivation(monCentreEntite().getId(), citoyenId, request.actif(), moi().toString());
    }

    private Centre monCentreEntite() {
        return centres.findFirstByAdministrateurId(moi())
                .orElseThrow(() -> new ResourceNotFoundException("Aucun centre n'est associé à ce compte administrateur."));
    }

    private static UUID moi() {
        return Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identifiant utilisateur invalide."));
    }
}
