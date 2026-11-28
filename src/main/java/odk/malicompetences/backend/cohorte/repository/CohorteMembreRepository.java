package odk.malicompetences.backend.cohorte.repository;

import odk.malicompetences.backend.cohorte.entity.CohorteMembre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CohorteMembreRepository extends JpaRepository<CohorteMembre, UUID> {

    List<CohorteMembre> findByCohorteIdOrderByLigneAsc(UUID cohorteId);

    Optional<CohorteMembre> findByCohorteIdAndCitoyenId(UUID cohorteId, UUID citoyenId);
}
