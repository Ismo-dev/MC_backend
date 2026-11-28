package odk.malicompetences.backend.citoyen.service;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.mapper.CitoyenMapper;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.citoyen.dto.CitoyenRequest;
import odk.malicompetences.backend.citoyen.dto.CitoyenResponse;
import odk.malicompetences.backend.citoyen.entity.Disponibilite;
import odk.malicompetences.backend.citoyen.entity.Sexe;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.repository.CommuneRepository;
import odk.malicompetences.backend.portfolio.service.PortfolioMediaStorageService;
import odk.malicompetences.backend.portfolio.entity.TypeMedia;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class CitoyenService {

    private final CitoyenRepository citoyenRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CitoyenMapper citoyenMapper;
    private final CommuneRepository communeRepository;
    private final PortfolioMediaStorageService mediaStorage;
    private odk.malicompetences.backend.territoire.service.QuartierVillageService quartiers;
    private odk.malicompetences.backend.territoire.repository.TerritoireRepository territoires;

    /** Rattachement territorial fin et diaspora (cahier des charges v2.0, §2.2). */
    @org.springframework.beans.factory.annotation.Autowired
    void setTerritoire(odk.malicompetences.backend.territoire.service.QuartierVillageService quartiers,
                       odk.malicompetences.backend.territoire.repository.TerritoireRepository territoires) {
        this.quartiers = quartiers;
        this.territoires = territoires;
    }

    public CitoyenService(
            CitoyenRepository citoyenRepository,
            UtilisateurRepository utilisateurRepository,
            CitoyenMapper citoyenMapper,
            CommuneRepository communeRepository,
            PortfolioMediaStorageService mediaStorage
    ) {
        this.citoyenRepository = citoyenRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.citoyenMapper = citoyenMapper;
        this.communeRepository = communeRepository;
        this.mediaStorage = mediaStorage;
    }

    public CitoyenResponse creer(UUID utilisateurId, CitoyenRequest request) {

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"
                ));

        if (utilisateur.getRole() != Role.CITOYEN) {
            throw new IllegalArgumentException("Le compte associé doit avoir le rôle CITOYEN");
        }
        if (citoyenRepository.existsById(utilisateurId)) {
            throw new IllegalStateException(
                    "Le profil citoyen existe déjà"
            );
        }

        Citoyen citoyen = new Citoyen();

        citoyen.setId(utilisateur.getId());
        citoyen.setUtilisateur(utilisateur);
        citoyen.setCodePasseport(genererCodePasseport());
        citoyen.setNom(request.nom());
        citoyen.setPrenom(request.prenom());
        citoyen.setSexe(request.sexe() == null || request.sexe().isBlank() ? null : Sexe.valueOf(request.sexe()));
        citoyen.setPhotoUrl(request.photoUrl());
        citoyen.setDisponibilite(
                request.disponibilite() != null
                        ? request.disponibilite()
                        : Disponibilite.DISPONIBLE
        );
        if (request.communeId() != null) {
            citoyen.definirCommuneReference(communeRepository.findById(request.communeId())
                    .orElseThrow(() -> new IllegalArgumentException("Commune introuvable")), odk.malicompetences.backend.localisation.entity.SourceLocalisation.DECLARATION);
        }

        return citoyenMapper.toResponse(
                citoyenRepository.save(citoyen)
        );
    }

    @Transactional(readOnly = true)
    public CitoyenResponse trouverParId(UUID id) {
        Citoyen citoyen = citoyenRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Citoyen introuvable"
                ));

        return citoyenMapper.toResponse(citoyen);
    }

    public CitoyenResponse modifierMonProfil(UUID utilisateurId, CitoyenRequest request) {
        Citoyen citoyen = citoyenRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil citoyen introuvable"));
        citoyen.setNom(request.nom());
        citoyen.setPrenom(request.prenom());
        citoyen.setSexe(request.sexe() == null || request.sexe().isBlank() ? null : Sexe.valueOf(request.sexe()));
        citoyen.setPhotoUrl(request.photoUrl());
        citoyen.setDisponibilite(request.disponibilite() == null ? citoyen.getDisponibilite() : request.disponibilite());
        citoyen.definirCommuneReference(request.communeId() == null ? null : communeRepository.findById(request.communeId())
                .orElseThrow(() -> new IllegalArgumentException("Commune introuvable")), odk.malicompetences.backend.localisation.entity.SourceLocalisation.DECLARATION);
        appliquerTerritoire(citoyen, request, utilisateurId);
        return citoyenMapper.toResponse(citoyenRepository.save(citoyen));
    }

    /**
     * Quartier/village et diaspora. Un champ absent ne change rien (compatibilité des anciens clients) ; un quartier
     * qui n'est plus dans la commune du citoyen est retiré.
     */
    private void appliquerTerritoire(Citoyen citoyen, CitoyenRequest request, UUID citoyenId) {
        if (request.quartierVillageId() != null && quartiers != null) {
            citoyen.setQuartierVillage(quartiers.pourCitoyen(request.quartierVillageId(), citoyen.getCommune(), citoyenId));
        } else if (citoyen.getQuartierVillage() != null && (citoyen.getCommune() == null
                || !citoyen.getQuartierVillage().getCommune().getId().equals(citoyen.getCommune().getId()))) {
            citoyen.setQuartierVillage(null);
        }
        if (request.paysResidence() != null) {
            citoyen.setPaysResidence(pays(request.paysResidence()));
        }
        if (request.territoireOrigineId() != null) {
            citoyen.setTerritoireOrigine(regionOuDistrict(request.territoireOrigineId()));
        }
        if (request.territoireInterventionId() != null) {
            citoyen.setTerritoireIntervention(regionOuDistrict(request.territoireInterventionId()));
        }
        if (request.prestationsLocales() != null) {
            citoyen.setPrestationsLocales(request.prestationsLocales());
        }
    }

    /** Code pays ISO 3166 alpha-2 en majuscules ; vide ou « ML » = réside au Mali (null). */
    static String pays(String saisie) {
        String code = saisie.trim().toUpperCase(java.util.Locale.ROOT);
        if (code.isEmpty() || code.equals("ML")) {
            return null;
        }
        if (!java.util.Locale.getISOCountries(java.util.Locale.IsoCountryCode.PART1_ALPHA2).contains(code)) {
            throw new IllegalArgumentException("Pays de résidence inconnu : « " + saisie + " » (code ISO à 2 lettres).");
        }
        return code;
    }

    private odk.malicompetences.backend.territoire.entity.Territoire regionOuDistrict(UUID id) {
        var t = territoires.findById(id).orElseThrow(() -> new IllegalArgumentException("Territoire introuvable."));
        if (t.getNiveau() == odk.malicompetences.backend.territoire.entity.NiveauTerritoire.CERCLE) {
            throw new IllegalArgumentException("Indiquez une région ou le District de Bamako, pas un cercle.");
        }
        return t;
    }

    public CitoyenResponse mettreAJourPhoto(UUID utilisateurId, MultipartFile fichier) {
        Citoyen citoyen = citoyenRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil citoyen introuvable"));

        String anciennePhoto = citoyen.getPhotoUrl();
        String nouvellePhoto = mediaStorage.store(fichier, TypeMedia.IMAGE);
        citoyen.setPhotoUrl(nouvellePhoto);
        CitoyenResponse response = citoyenMapper.toResponse(citoyenRepository.save(citoyen));
        if (anciennePhoto != null && !anciennePhoto.equals(nouvellePhoto)) {
            mediaStorage.delete(anciennePhoto);
        }
        return response;
    }

    public CitoyenResponse supprimerPhoto(UUID utilisateurId) {
        Citoyen citoyen = citoyenRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil citoyen introuvable"));
        String anciennePhoto = citoyen.getPhotoUrl();
        citoyen.setPhotoUrl(null);
        CitoyenResponse response = citoyenMapper.toResponse(citoyenRepository.save(citoyen));
        if (anciennePhoto != null && !anciennePhoto.isBlank()) {
            mediaStorage.delete(anciennePhoto);
        }
        return response;
    }

    private String genererCodePasseport() {
        return "MC-" +
                java.time.Year.now().getValue() +
                "-" +
                UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 6)
                        .toUpperCase();
    }

    public CitoyenResponse modifier(UUID id, CitoyenRequest request) {
        Citoyen citoyen = citoyenRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Citoyen introuvable"));

        citoyen.setNom(request.nom());
        citoyen.setPrenom(request.prenom());
        citoyen.setSexe(request.sexe() == null || request.sexe().isBlank() ? null : Sexe.valueOf(request.sexe()));
        citoyen.setPhotoUrl(request.photoUrl());
        citoyen.setDisponibilite(request.disponibilite());
        citoyen.definirCommuneReference(request.communeId() == null ? null : communeRepository.findById(request.communeId())
                .orElseThrow(() -> new IllegalArgumentException("Commune introuvable")), odk.malicompetences.backend.localisation.entity.SourceLocalisation.DECLARATION);
        appliquerTerritoire(citoyen, request, id);

        Citoyen citoyenModifie = citoyenRepository.save(citoyen);

        return citoyenMapper.toResponse(citoyenModifie);
    }

}