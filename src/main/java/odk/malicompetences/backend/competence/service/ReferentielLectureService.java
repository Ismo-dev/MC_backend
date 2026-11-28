package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.competence.mapper.DomeMapper;

import odk.malicompetences.backend.competence.repository.MetierRepository;
import odk.malicompetences.backend.competence.dto.MetierResume;
import odk.malicompetences.backend.competence.entity.BrancheActivite;
import odk.malicompetences.backend.competence.repository.BrancheActiviteRepository;
import odk.malicompetences.backend.competence.dto.SecteurActiviteResume;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Consultation du référentiel secteurs / métiers (lecture seule ; l'écriture reste dans l'administration). */
@Service
@Transactional(readOnly = true)
public class ReferentielLectureService {

    private final BrancheActiviteRepository secteurRepository;
    private final MetierRepository metierRepository;

    public ReferentielLectureService(BrancheActiviteRepository secteurRepository, MetierRepository metierRepository) {
        this.secteurRepository = secteurRepository;
        this.metierRepository = metierRepository;
    }

    public List<SecteurActiviteResume> secteurs() {
        return secteurRepository.findAll().stream()
                .sorted(Comparator.comparing(BrancheActivite::getNom, String.CASE_INSENSITIVE_ORDER))
                .map(DomeMapper::secteurActiviteResume)
                .toList();
    }

    public SecteurActiviteResume secteur(UUID id) {
        return secteurRepository.findById(id)
                .map(DomeMapper::secteurActiviteResume)
                .orElseThrow(() -> new ResourceNotFoundException("Secteur d'activité introuvable avec l'id : " + id));
    }

    public List<MetierResume> metiers(UUID secteurId, String q) {
        String recherche = q == null || q.isBlank() ? null : q.trim();
        return metierRepository.rechercher(secteurId, recherche).stream().map(DomeMapper::metierResume).toList();
    }

    public MetierResume metier(UUID id) {
        return metierRepository.findById(id)
                .map(DomeMapper::metierResume)
                .orElseThrow(() -> new ResourceNotFoundException("Métier introuvable avec l'id : " + id));
    }
}
