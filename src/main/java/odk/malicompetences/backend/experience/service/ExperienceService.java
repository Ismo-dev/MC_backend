package odk.malicompetences.backend.experience.service;

import odk.malicompetences.backend.permission.entity.CodePermission;

import odk.malicompetences.backend.experience.entity.Experience;
import odk.malicompetences.backend.experience.mapper.ExperienceMapper;
import odk.malicompetences.backend.experience.repository.ExperienceRepository;
import odk.malicompetences.backend.experience.dto.ExperienceRequest;
import odk.malicompetences.backend.experience.dto.ExperienceResponse;

import odk.malicompetences.backend.common.security.Acces;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ExperienceService {

    private final ExperienceRepository experienceRepository;
    private final CitoyenRepository citoyenRepository;
    private final CitoyenCompetenceRepository citoyenCompetenceRepository;
    private final ExperienceMapper experienceMapper;

    public ExperienceService(
            ExperienceRepository experienceRepository,
            CitoyenRepository citoyenRepository,
            CitoyenCompetenceRepository citoyenCompetenceRepository,
            ExperienceMapper experienceMapper
    ) {
        this.experienceRepository = experienceRepository;
        this.citoyenRepository = citoyenRepository;
        this.citoyenCompetenceRepository = citoyenCompetenceRepository;
        this.experienceMapper = experienceMapper;
    }

    public ExperienceResponse creerExperience(ExperienceRequest request) {
        Acces.exigerProprietaire(request.citoyenId(), CodePermission.PROFILE_MANAGE_OWN);
        Citoyen citoyen = citoyenRepository.findById(request.citoyenId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Citoyen non trouvé avec l'id : " + request.citoyenId()));

        Set<CitoyenCompetence> competences = new HashSet<>();
        if (request.citoyenCompetenceIds() != null && !request.citoyenCompetenceIds().isEmpty()) {
            competences = new HashSet<>(citoyenCompetenceRepository.findAllById(request.citoyenCompetenceIds()));
            if (competences.size() != request.citoyenCompetenceIds().size()
                    || competences.stream().anyMatch(
                            competence -> !competence.getCitoyen().getId().equals(request.citoyenId())
                    )) {
                throw new ResourceNotFoundException(
                        "Une ou plusieurs compétences du citoyen sont introuvables"
                );
            }
        }

        Experience experience = experienceMapper.toEntity(request, citoyen, competences);
        Experience saved = experienceRepository.save(experience);
        return experienceMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ExperienceResponse> listerParCitoyen(UUID citoyenId) {
        Acces.exigerProprietaire(citoyenId, CodePermission.PROFILE_MANAGE_OWN);
        return experienceRepository.findByCitoyenId(citoyenId).stream()
                .map(experienceMapper::toResponse)
                .collect(Collectors.toList());
    }

    public ExperienceResponse modifier(UUID id, UUID citoyenId, ExperienceRequest request) {
        Experience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expérience introuvable"));
        Acces.exigerProprietaire(experience.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        if (!experience.getCitoyen().getId().equals(citoyenId)
                || (request.citoyenId() != null
                && !request.citoyenId().equals(experience.getCitoyen().getId()))) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Une expérience ne peut pas être transférée vers un autre citoyen"
            );
        }

        experience.setTitre(request.titre());
        experience.setDescription(request.description());
        experience.setEntreprise(request.entreprise());
        experience.setDateDebut(request.dateDebut());
        experience.setDateFin(request.dateFin());
        experience.setEnCours(request.enCours());

        experience.getCompetences().clear();

        if (request.citoyenCompetenceIds() != null) {
            Set<CitoyenCompetence> competences =
                    new HashSet<>(citoyenCompetenceRepository
                            .findAllById(request.citoyenCompetenceIds()));

            if (competences.size() != request.citoyenCompetenceIds().size()
                    || competences.stream().anyMatch(
                            competence -> !competence.getCitoyen().getId()
                                    .equals(experience.getCitoyen().getId())
                    )) {
                throw new ResourceNotFoundException(
                        "Une ou plusieurs compétences du citoyen sont introuvables");
            }

            experience.getCompetences().addAll(competences);
        }

        return experienceMapper.toResponse(
                experienceRepository.save(experience)
        );
    }

    @Transactional(readOnly = true)
    public ExperienceResponse trouverPourCitoyen(UUID id, UUID citoyenId) {
        Experience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expérience introuvable"));
        if (!experience.getCitoyen().getId().equals(citoyenId)) {
            throw new ResourceNotFoundException("Expérience introuvable");
        }
        Acces.exigerProprietaire(citoyenId, CodePermission.PROFILE_MANAGE_OWN);
        return experienceMapper.toResponse(experience);
    }

    public void supprimer(UUID id, UUID citoyenId) {
        Experience experience = experienceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expérience introuvable"));
        if (!experience.getCitoyen().getId().equals(citoyenId)) {
            throw new ResourceNotFoundException("Expérience introuvable");
        }
        Acces.exigerProprietaire(citoyenId, CodePermission.PROFILE_MANAGE_OWN);
        experienceRepository.delete(experience);
    }




    /** L'identifiant du citoyen de l'URL doit être celui de la requête. */
    public ExperienceResponse creerExperience(java.util.UUID citoyenId, ExperienceRequest request) {
        if (!citoyenId.equals(request.citoyenId())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "L'identifiant du citoyen dans l'URL doit correspondre à celui de la requête");
        }
        return creerExperience(request);
    }
}
