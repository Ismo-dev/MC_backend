package odk.malicompetences.backend.centre.repository;

import odk.malicompetences.backend.centre.entity.Centre;
import odk.malicompetences.backend.centre.entity.StatutCentre;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CentreRepository extends JpaRepository<Centre, UUID> {
    java.util.Optional<Centre> findFirstByAdministrateurId(UUID administrateurId);

    List<Centre> findByStatut(StatutCentre statut);
}
