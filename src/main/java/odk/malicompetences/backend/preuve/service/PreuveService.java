package odk.malicompetences.backend.preuve.service;

import odk.malicompetences.backend.competence.entity.EtatCompetence;

import odk.malicompetences.backend.validation.entity.ActionJournal;

import odk.malicompetences.backend.validation.service.JournalValidationService;

import odk.malicompetences.backend.competence.service.CycleCompetence;

import odk.malicompetences.backend.permission.entity.CodePermission;

import odk.malicompetences.backend.preuve.dto.CitoyenPreuveResponse;
import odk.malicompetences.backend.preuve.entity.Preuve;
import odk.malicompetences.backend.preuve.mapper.PreuveMapper;
import odk.malicompetences.backend.preuve.repository.PreuveRepository;
import odk.malicompetences.backend.preuve.dto.PreuveRequest;
import odk.malicompetences.backend.preuve.dto.PreuveResponse;
import odk.malicompetences.backend.preuve.entity.TypePreuve;

import odk.malicompetences.backend.common.security.Acces;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.portfolio.service.PortfolioMediaStorageService;
import odk.malicompetences.backend.portfolio.entity.TypeMedia;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PreuveService {

    private final JournalValidationService journal;

    private final PreuveRepository preuveRepository;
    private final CitoyenCompetenceRepository citoyenCompetenceRepository;
    private final PreuveMapper preuveMapper;
    private final PortfolioMediaStorageService mediaStorage;
    private final odk.malicompetences.backend.parcours.service.ReglesModaliteService reglesModalite;

    public PreuveService(
            PreuveRepository preuveRepository,
            CitoyenCompetenceRepository citoyenCompetenceRepository,
            PreuveMapper preuveMapper,
            PortfolioMediaStorageService mediaStorage,
            odk.malicompetences.backend.parcours.service.ReglesModaliteService reglesModalite,
            JournalValidationService journal
    ) {
        this.journal = journal;
        this.preuveRepository = preuveRepository;
        this.citoyenCompetenceRepository = citoyenCompetenceRepository;
        this.preuveMapper = preuveMapper;
        this.mediaStorage = mediaStorage;
        this.reglesModalite = reglesModalite;
    }

    public PreuveResponse creerPreuve(PreuveRequest request) {
        CitoyenCompetence citoyenCompetence = citoyenCompetenceRepository.findById(request.citoyenCompetenceId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Compétence du citoyen non trouvée avec l'id : " + request.citoyenCompetenceId()));

        Acces.exigerProprietaire(citoyenCompetence.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        verifierTypeAutorise(citoyenCompetence, request.type());
        Preuve preuve = preuveMapper.toEntity(request, citoyenCompetence);
        Preuve saved = preuveRepository.save(preuve);
        marquerAttestee(citoyenCompetence, request.type() == null ? null : request.type().name());
        return preuveMapper.toResponse(saved);
    }

    public CitoyenPreuveResponse creerPreuveFichier(
            UUID citoyenCompetenceId,
            TypePreuve type,
            MultipartFile fichier
    ) {
        CitoyenCompetence competence = citoyenCompetenceRepository.findById(citoyenCompetenceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Compétence du citoyen introuvable"
                ));
        Acces.exigerProprietaire(competence.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        verifierTypeAutorise(competence, type);
        TypeMedia mediaType = typeMedia(fichier);
        String originalName = fichier == null ? null : fichier.getOriginalFilename();
        String safeName = originalName == null ? "" : originalName.replace('\\', '/');
        safeName = safeName.substring(safeName.lastIndexOf('/') + 1).trim();
        if (safeName.isBlank()) {
            throw new IllegalArgumentException("Le nom du fichier est obligatoire");
        }
        String titre = safeName.length() > 200 ? safeName.substring(0, 200) : safeName;
        String url = mediaStorage.store(fichier, mediaType);

        Preuve preuve = new Preuve();
        preuve.setCitoyenCompetence(competence);
        preuve.setType(type);
        preuve.setTitre(titre);
        preuve.setFichierUrl(url);
        preuve.setDateDepot(java.time.LocalDateTime.now());
        Preuve saved = preuveRepository.save(preuve);
        competence.getPreuves().add(saved);
        marquerAttestee(competence, type == null ? null : type.name());
        return PreuveMapper.citoyenPreuveResponse(saved);
    }

    private TypeMedia typeMedia(MultipartFile fichier) {
        String originalName = fichier == null ? null : fichier.getOriginalFilename();
        String lowerName = originalName == null ? "" : originalName.toLowerCase(java.util.Locale.ROOT);
        if (lowerName.matches(".*\\.(jpg|jpeg|png|webp)$")) return TypeMedia.IMAGE;
        if (lowerName.matches(".*\\.(mp4|mov|webm)$")) return TypeMedia.VIDEO;
        if (lowerName.matches(".*\\.(pdf|doc|docx)$")) return TypeMedia.DOCUMENT;
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Format de fichier non pris en charge."
        );
    }

    @Transactional(readOnly = true)
    public List<PreuveResponse> listerParCitoyenCompetence(UUID citoyenCompetenceId) {
        CitoyenCompetence competence = citoyenCompetenceRepository.findById(citoyenCompetenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Compétence du citoyen introuvable"));
        Acces.exigerProprietaire(competence.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return preuveRepository.findByCitoyenCompetenceId(citoyenCompetenceId).stream()
                .map(preuveMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CitoyenPreuveResponse> listerPourCompetenceCitoyen(
            UUID citoyenCompetenceId
    ) {
        CitoyenCompetence competence = citoyenCompetenceRepository.findById(citoyenCompetenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Compétence du citoyen introuvable"));
        Acces.exigerProprietaire(competence.getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return preuveRepository.findByCitoyenCompetenceId(citoyenCompetenceId).stream()
                .map(PreuveMapper::citoyenPreuveResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CitoyenPreuveResponse> listerMesPreuves(UUID citoyenId) {
        Acces.exigerProprietaire(citoyenId, CodePermission.PROFILE_MANAGE_OWN);
        return preuveRepository.findByCitoyenCompetenceCitoyenId(citoyenId).stream()
                .map(PreuveMapper::citoyenPreuveResponse)
                .toList();
    }

    public PreuveResponse modifierPreuve(UUID id, PreuveRequest request) {
        Preuve preuve = preuveRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Preuve non trouvée avec l'id : " + id));
        Acces.exigerProprietaire(preuve.getCitoyenCompetence().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        verifierTypeAutorise(preuve.getCitoyenCompetence(), request.type());

        preuveMapper.updateEntity(request, preuve);
        Preuve updated = preuveRepository.save(preuve);
        return preuveMapper.toResponse(updated);
    }

    public void supprimerPreuve(UUID id) {
        Preuve preuve = preuveRepository.findById(id)
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Preuve non trouvée avec l'id : " + id));
        Acces.exigerProprietaire(preuve.getCitoyenCompetence().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        preuveRepository.delete(preuve);
    }

    public PreuveResponse getById(UUID id) {
        Preuve preuve = preuveRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Preuve introuvable"));

        Acces.exigerProprietaire(preuve.getCitoyenCompetence().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return preuveMapper.toResponse(preuve);
    }

    @Transactional(readOnly = true)
    public CitoyenPreuveResponse trouverPourCitoyen(UUID id) {
        Preuve preuve = preuveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Preuve introuvable"));
        Acces.exigerProprietaire(preuve.getCitoyenCompetence().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        return PreuveMapper.citoyenPreuveResponse(preuve);
    }

    public PreuveResponse modifier(UUID id, PreuveRequest request) {
        Preuve preuve = preuveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Preuve introuvable"));
        Acces.exigerProprietaire(preuve.getCitoyenCompetence().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);
        verifierTypeAutorise(preuve.getCitoyenCompetence(), request.type());

        preuve.setType(request.type());
        preuve.setTitre(request.titre());
        preuve.setDescription(request.description());
        preuve.setFichierUrl(request.fichierUrl());

        return preuveMapper.toResponse(
                preuveRepository.save(preuve)
        );
    }

    public void supprimer(UUID id) {
        Preuve preuve = preuveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Preuve introuvable"));
        Acces.exigerProprietaire(preuve.getCitoyenCompetence().getCitoyen().getId(), CodePermission.PROFILE_MANAGE_OWN);

        preuveRepository.delete(preuve);
    }

    /**
     * Le type de preuve doit correspondre au parcours de la compétence :
     * formel = diplôme, certificat, attestation, attestation de stage ; informel = certificat d'un centre professionnel.
     * Les preuves produites par la plateforme (évaluation pratique, test numérique…) ne peuvent pas être déposées.
     */
    private void verifierTypeAutorise(CitoyenCompetence competence, TypePreuve type) {
        // Secteur non précisé mais un seul possible pour cette compétence : il s'applique d'office.
        var secteur = competence.getParcours();
        var possibles = competence.getCompetence() == null ? java.util.List.<odk.malicompetences.backend.competence.entity.ParcoursCompetence>of()
                : competence.getCompetence().getParcoursAutorises();
        if (secteur == null && possibles.size() == 1) {
            secteur = possibles.get(0);
            competence.setParcours(secteur);
        }
        var parcoursEffectif = secteur;
        // Pièces admissibles configurées pour la compétence (validation documentaire) ; sinon règle du parcours.
        var autorises = competence.getCompetence() == null
                ? odk.malicompetences.backend.competence.entity.ParcoursCompetence.preuvesDeposables(parcoursEffectif)
                : reglesModalite.piecesDocumentairesConfigurees(competence.getCompetence().getId())
                        .orElseGet(() -> odk.malicompetences.backend.competence.entity.ParcoursCompetence.preuvesDeposables(parcoursEffectif));
        if (type == null || !autorises.contains(type)) {
            String parcours = secteur == null ? "" : switch (secteur) {
                case FORMEL -> " Pour le secteur formel : diplôme, certificat, attestation ou attestation de stage.";
                case INFORMEL -> " Pour le secteur informel : certificat d'un centre professionnel, "
                        + "ou demandez un test de validation dans un centre.";
            };
            throw new IllegalArgumentException("Ce type de preuve n'est pas accepté pour cette compétence." + parcours);
        }
    }

    /**
     * Une preuve jointe engage la vérification (NON_VERIFIEE / REJETEE / A_REVALIDER → EN_COURS).
     * Chaque dépôt est tracé dans le journal de validation, avec son type.
     */
    private void marquerAttestee(CitoyenCompetence competence, String typePreuve) {
        EtatCompetence avant = competence.getEtat();
        if (CycleCompetence.preuveDeposee(competence)) {
            citoyenCompetenceRepository.save(competence);
        }
        journal.tracer(competence, avant, ActionJournal.PREUVE_DEPOSEE, typePreuve, null, null);
    }


}