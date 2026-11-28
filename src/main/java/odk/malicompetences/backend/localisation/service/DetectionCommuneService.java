package odk.malicompetences.backend.localisation.service;

import odk.malicompetences.backend.localisation.dto.LocalisationDtos.CommuneDetectee;
import odk.malicompetences.backend.localisation.dto.LocalisationDtos.Position;
import odk.malicompetences.backend.localisation.mapper.LocalisationMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Commune proposée à l'inscription d'après la position GPS (public, limité à 20 demandes par minute et par adresse). */
@Service
@Transactional(readOnly = true)
public class DetectionCommuneService {

    private final RechercheCommuneProche recherche;
    private final LocalisationMapper mapper;
    private final LimiteurDebit limiteur = new LimiteurDebit(20, 60_000);

    public DetectionCommuneService(RechercheCommuneProche recherche, LocalisationMapper mapper) {
        this.recherche = recherche;
        this.mapper = mapper;
    }

    public CommuneDetectee detecter(Position position, String adresseClient) {
        if (!limiteur.autoriser(adresseClient)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Trop de demandes, réessayez dans une minute.");
        }
        return recherche.trouver(position.latitude(), position.longitude())
                .map(mapper::detectee)
                .orElseGet(mapper::aucune);
    }
}
