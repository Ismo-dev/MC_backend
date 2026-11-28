package odk.malicompetences.backend.besoin.repository;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.besoin.entity.StatutBesoin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BesoinRepository extends JpaRepository<Besoin, UUID> {
    List<Besoin> findAllByOrganisationId(UUID organisationId);
    long countByOrganisation_IdAndStatut(UUID organisationId, StatutBesoin statut);
}
