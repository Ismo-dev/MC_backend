package odk.malicompetences.backend.centre.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.centre.dto.AgrementDtos.AgrementRequest;
import odk.malicompetences.backend.centre.dto.AgrementDtos.AgrementResponse;
import odk.malicompetences.backend.centre.dto.AgrementDtos.HabilitationRequest;
import odk.malicompetences.backend.centre.dto.AgrementDtos.HabilitationResponse;
import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.entity.CentreCompetence;
import odk.malicompetences.backend.centre.mapper.AgrementMapper;
import odk.malicompetences.backend.centre.repository.CentreCompetenceRepository;
import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.repository.CompetenceRepository;
import odk.malicompetences.backend.evaluateur.entity.EvaluateurCentre;
import odk.malicompetences.backend.evaluateur.entity.EvaluateurHabilitation;
import odk.malicompetences.backend.evaluateur.repository.EvaluateurCentreRepository;
import odk.malicompetences.backend.evaluateur.repository.EvaluateurHabilitationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Agrément des centres (statut + compétences évaluables) et habilitations des évaluateurs.
 * L'agrément relève de l'administration nationale ; l'habilitation d'un évaluateur peut aussi
 * être réglée par l'administrateur de son centre, dans la limite des compétences agréées.
 */
@Service
@Transactional
public class AgrementCentreService {

    private final CentreRepository centres;
    private final CentreCompetenceRepository agrements;
    private final CompetenceRepository competences;
    private final EvaluateurCentreRepository evaluateurs;
    private final EvaluateurHabilitationRepository habilitations;
    private final AuditLogService audit;
    private final AgrementMapper mapper;

    public AgrementCentreService(CentreRepository centres, CentreCompetenceRepository agrements,
                                 CompetenceRepository competences, EvaluateurCentreRepository evaluateurs,
                                 EvaluateurHabilitationRepository habilitations, AuditLogService audit,
                                 AgrementMapper mapper) {
        this.centres = centres;
        this.agrements = agrements;
        this.competences = competences;
        this.evaluateurs = evaluateurs;
        this.habilitations = habilitations;
        this.audit = audit;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AgrementResponse lireAgrement(UUID centreId) {
        Centre centre = centre(centreId);
        exigerGestionnaire(centre);
        return agrement(centre);
    }

    /** Les agréments retirés sont désactivés (historique conservé), les nouveaux sont créés. */
    public AgrementResponse modifierAgrement(UUID centreId, AgrementRequest request) {
        Centre centre = centre(centreId);
        centre.setStatut(request.statut());
        centres.save(centre);
        LocalDate jour = LocalDate.now();
        Set<UUID> voulues = new HashSet<>(request.competenceIds());
        Map<UUID, CentreCompetence> existants = new HashMap<>();
        for (CentreCompetence a : agrements.findByCentre_Id(centreId)) existants.put(a.getCompetence().getId(), a);
        for (CentreCompetence a : existants.values()) {
            boolean garder = voulues.contains(a.getCompetence().getId());
            if (a.isActif() != garder) {
                a.setActif(garder);
                a.setDateFin(garder ? null : jour);
                if (garder) a.setDateDebut(jour);
                agrements.save(a);
            }
        }
        for (UUID competenceId : voulues) {
            if (existants.containsKey(competenceId)) continue;
            Competence competence = competences.findById(competenceId)
                    .orElseThrow(() -> new IllegalArgumentException("Compétence introuvable."));
            CentreCompetence a = new CentreCompetence();
            a.setCentre(centre);
            a.setCompetence(competence);
            a.setActif(true);
            a.setDateDebut(jour);
            agrements.save(a);
        }
        audit.enregistrer("CENTRE_AGREMENT_MODIFIE:" + request.statut(), "Centre", centreId, "SUCCESS");
        return agrement(centre);
    }

    @Transactional(readOnly = true)
    public HabilitationResponse lireHabilitation(UUID centreId, UUID citoyenId) {
        exigerGestionnaire(centre(centreId));
        return habilitation(evaluateur(citoyenId, centreId));
    }

    public HabilitationResponse modifierHabilitation(UUID centreId, UUID citoyenId, HabilitationRequest request) {
        exigerGestionnaire(centre(centreId));
        EvaluateurCentre e = evaluateur(citoyenId, centreId);
        e.setDateFinHabilitation(request.dateFin());
        evaluateurs.save(e);
        habilitations.deleteByEvaluateurCentre_Id(e.getId());
        habilitations.flush();
        if (request.competenceIds() != null) {
            Set<UUID> agreees = new HashSet<>();
            valables(centreId).forEach(a -> agreees.add(a.getCompetence().getId()));
            for (UUID competenceId : new LinkedHashSet<>(request.competenceIds())) {
                if (!agreees.contains(competenceId)) {
                    throw new IllegalArgumentException("Le centre n'est pas agréé pour l'une des compétences choisies.");
                }
                EvaluateurHabilitation h = new EvaluateurHabilitation();
                h.setEvaluateurCentre(e);
                h.setCompetence(competences.getReferenceById(competenceId));
                habilitations.save(h);
            }
        }
        audit.enregistrer("EVALUATEUR_HABILITATION_MODIFIEE", "EvaluateurCentre", e.getId(), "SUCCESS");
        return habilitation(e);
    }

    private AgrementResponse agrement(Centre centre) {
        return mapper.agrement(centre, valables(centre.getId()));
    }

    private HabilitationResponse habilitation(EvaluateurCentre e) {
        return mapper.habilitation(e, habilitations.findByEvaluateurCentre_Id(e.getId()));
    }

    private List<CentreCompetence> valables(UUID centreId) {
        LocalDate jour = LocalDate.now();
        return agrements.findByCentre_Id(centreId).stream().filter(a -> a.valableLe(jour)).toList();
    }

    private EvaluateurCentre evaluateur(UUID citoyenId, UUID centreId) {
        return evaluateurs.findByCitoyenIdAndCentreId(citoyenId, centreId)
                .orElseThrow(() -> new ResourceNotFoundException("Cet évaluateur n'est pas désigné dans ce centre."));
    }

    private Centre centre(UUID id) {
        return centres.findById(id).orElseThrow(() -> new ResourceNotFoundException("Centre introuvable."));
    }

    /** L'administration nationale agit partout ; un administrateur de centre, sur son propre centre seulement. */
    private static void exigerGestionnaire(Centre centre) {
        if (Acces.estAdministrateur()) return;
        boolean gere = centre.getAdministrateur() != null
                && Acces.utilisateurId().map(centre.getAdministrateur().getId()::equals).orElse(false);
        if (!gere) {
            throw new AccessDeniedException("Vous ne gérez pas ce centre.");
        }
    }
}
