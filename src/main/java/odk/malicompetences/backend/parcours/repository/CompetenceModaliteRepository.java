package odk.malicompetences.backend.parcours.repository;

import odk.malicompetences.backend.parcours.entity.CompetenceModalite;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CompetenceModaliteRepository extends JpaRepository<CompetenceModalite, UUID> {

    List<CompetenceModalite> findByCompetenceIdOrderByOrdreAsc(UUID competenceId);

    void deleteByCompetenceId(UUID competenceId);
}
