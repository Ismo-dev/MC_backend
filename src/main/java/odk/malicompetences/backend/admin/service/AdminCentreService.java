package odk.malicompetences.backend.admin.service;

import odk.malicompetences.backend.admin.dto.AdministrateurCentreResponse;
import odk.malicompetences.backend.admin.dto.CentreAdminResponse;
import odk.malicompetences.backend.admin.mapper.AdminMapper;
import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.repository.CentreCompetenceRepository;
import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.service.RoleEffectif;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Centres vus par l'administration nationale : liste et rattachement de leur administrateur. */
@Service
@Transactional
public class AdminCentreService {

    private final CentreRepository centres;
    private final CentreCompetenceRepository agrements;
    private final UtilisateurRepository utilisateurs;
    private final AuditLogService audit;
    private final AdminMapper mapper;

    public AdminCentreService(CentreRepository centres, CentreCompetenceRepository agrements,
                              UtilisateurRepository utilisateurs, AuditLogService audit, AdminMapper mapper) {
        this.centres = centres;
        this.agrements = agrements;
        this.utilisateurs = utilisateurs;
        this.audit = audit;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<CentreAdminResponse> lister() {
        LocalDate jour = LocalDate.now();
        return centres.findAll().stream()
                .map(c -> mapper.centre(c, agrements.findByCentre_Id(c.getId()).stream().filter(a -> a.valableLe(jour)).count()))
                .toList();
    }

    /** Le droit CENTRE_ADMIN découle de ce rattachement (aucun rôle générique n'est attribué). */
    public AdministrateurCentreResponse definirAdministrateur(UUID centreId, UUID utilisateurId) {
        Centre centre = centre(centreId);
        Utilisateur utilisateur = utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        if (!RoleEffectif.peutAdministrerUnCentre(utilisateur)) {
            throw new IllegalArgumentException("Ce compte exerce déjà un rôle national et ne peut pas gérer un centre.");
        }
        centres.findFirstByAdministrateurId(utilisateurId)
                .filter(autre -> !autre.getId().equals(centreId))
                .ifPresent(autre -> {
                    throw new IllegalStateException("Ce compte gère déjà le centre « " + autre.getNom() + " » : un compte ne gère qu'un centre.");
                });
        centre.setAdministrateur(utilisateur);
        centres.save(centre);
        audit.enregistrer("CENTRE_ADMINISTRATEUR_RATTACHE", "Centre", centreId, "SUCCESS");
        return new AdministrateurCentreResponse(centreId, utilisateurId, "CENTRE_ADMIN");
    }

    /** Retirer le rattachement retire le droit CENTRE_ADMIN (rôle effectif recalculé à chaque requête). */
    public void retirerAdministrateur(UUID centreId) {
        Centre centre = centre(centreId);
        centre.setAdministrateur(null);
        centres.save(centre);
        audit.enregistrer("CENTRE_ADMINISTRATEUR_RETIRE", "Centre", centreId, "SUCCESS");
    }

    private Centre centre(UUID id) {
        return centres.findById(id).orElseThrow(() -> new ResourceNotFoundException("Centre introuvable"));
    }
}
