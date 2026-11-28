package odk.malicompetences.backend.centre.service;

import odk.malicompetences.backend.centre.dto.CommuneCentreDtos.CommuneCentreRequest;
import odk.malicompetences.backend.centre.dto.CommuneCentreDtos.CommuneCentreResponse;
import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.mapper.CentreMapper;
import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.territoire.repository.CommuneRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Commune d'un centre : le moteur de validation propose ainsi aux citoyens les centres proches d'eux. */
@Service
@Transactional
public class CentreLocalisationService {

    private final CentreRepository centres;
    private final CommuneRepository communes;
    private final CentreMapper mapper;

    public CentreLocalisationService(CentreRepository centres, CommuneRepository communes, CentreMapper mapper) {
        this.centres = centres;
        this.communes = communes;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public CommuneCentreResponse lire(UUID centreId) {
        return mapper.commune(centreGere(centreId));
    }

    public void definir(UUID centreId, CommuneCentreRequest request) {
        Centre centre = centreGere(centreId);
        if (request == null || request.communeId() == null) {
            centre.setCommune(null);
        } else {
            centre.setCommune(communes.findById(request.communeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Commune introuvable")));
        }
        centres.save(centre);
    }

    /** Administrateur national ou administrateur de ce centre. */
    private Centre centreGere(UUID centreId) {
        Centre centre = centres.findById(centreId).orElseThrow(() -> new ResourceNotFoundException("Centre introuvable"));
        boolean duCentre = centre.getAdministrateur() != null
                && Acces.utilisateurId().map(centre.getAdministrateur().getId()::equals).orElse(false);
        if (!Acces.estAdministrateur() && !duCentre) {
            throw new AccessDeniedException("Seul l'administrateur de ce centre ou un administrateur national peut le localiser.");
        }
        return centre;
    }
}
