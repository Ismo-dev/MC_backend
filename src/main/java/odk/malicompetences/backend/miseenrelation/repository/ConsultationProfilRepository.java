package odk.malicompetences.backend.miseenrelation.repository;

import odk.malicompetences.backend.miseenrelation.entity.ConsultationProfil;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ConsultationProfilRepository
        extends JpaRepository<ConsultationProfil, UUID> {

    /** Historique des consultations d'un profil, les plus récentes d'abord. */
    List<ConsultationProfil> findByCitoyenIdOrderByDateConsultationDesc(UUID citoyenId);

    /** Contacts consultés par un compte depuis une date (limite quotidienne de la recherche de proximité). */
    long countByUtilisateurIdAndDateConsultationAfter(UUID utilisateurId, java.time.LocalDateTime depuis);
}
