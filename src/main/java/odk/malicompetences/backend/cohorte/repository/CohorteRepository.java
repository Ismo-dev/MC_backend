package odk.malicompetences.backend.cohorte.repository;

import odk.malicompetences.backend.cohorte.entity.Cohorte;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CohorteRepository extends JpaRepository<Cohorte, UUID> {

    List<Cohorte> findByOrganisationIdOrderByImporteeLeDesc(UUID organisationId);

    List<Cohorte> findAllByOrderByImporteeLeDesc();
}
