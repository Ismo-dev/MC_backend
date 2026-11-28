package odk.malicompetences.backend.miseenrelation.service;

import odk.malicompetences.backend.miseenrelation.entity.ConsultationProfil;
import odk.malicompetences.backend.miseenrelation.repository.ConsultationProfilRepository;
import odk.malicompetences.backend.miseenrelation.dto.ConsultationProfilRequest;
import odk.malicompetences.backend.miseenrelation.dto.ConsultationProfilResponse;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ConsultationProfilService {

    private final ConsultationProfilRepository consultationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CitoyenRepository citoyenRepository;
    private final odk.malicompetences.backend.citoyen.service.ProfilCompletudeService profilCompletudeService;

    public ConsultationProfilService(
            ConsultationProfilRepository consultationRepository,
            UtilisateurRepository utilisateurRepository,
            CitoyenRepository citoyenRepository,
            odk.malicompetences.backend.citoyen.service.ProfilCompletudeService profilCompletudeService
    ) {
        this.consultationRepository = consultationRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.citoyenRepository = citoyenRepository;
        this.profilCompletudeService = profilCompletudeService;
    }

    public ConsultationProfilResponse enregistrerConsultation(ConsultationProfilRequest request) {
        Utilisateur utilisateur = utilisateurRepository.findById(request.utilisateurId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Utilisateur non trouvé"));
        Citoyen citoyen = citoyenRepository.findById(request.citoyenId())
                .orElseThrow(() -> new odk.malicompetences.backend.common.exception.ResourceNotFoundException("Citoyen non trouvé"));
        profilCompletudeService.exigerVisible(citoyen);

        ConsultationProfil consultation = new ConsultationProfil();
        consultation.setUtilisateur(utilisateur);
        consultation.setCitoyen(citoyen);
        consultation.setDateConsultation(LocalDateTime.now());

        ConsultationProfil saved = consultationRepository.save(consultation);

        return new ConsultationProfilResponse(
                saved.getId(),
                utilisateur.getId(),
                citoyen.getId(),
                citoyen.getPrenom() + " " + citoyen.getNom(),
                saved.getDateConsultation()
        );
    }

    @Transactional(readOnly = true)
    public List<ConsultationProfilResponse> listerConsultationsParCitoyen(UUID citoyenId) {
        return consultationRepository.findByCitoyenIdOrderByDateConsultationDesc(citoyenId).stream()
                .map(c -> new ConsultationProfilResponse(
                        c.getId(),
                        c.getUtilisateur().getId(),
                        c.getCitoyen().getId(),
                        c.getCitoyen().getPrenom() + " " + c.getCitoyen().getNom(),
                        c.getDateConsultation()
                ))
                .collect(Collectors.toList());
    }
}