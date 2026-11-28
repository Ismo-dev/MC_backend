package odk.malicompetences.backend.competence.repository;

import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.CompetenceOperationnelle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Nœuds DOME déclarables : niveaux 4 (appellations métier) et 5 (compétences opérationnelles). */
public interface CompetenceRepository extends JpaRepository<Competence, UUID> {

    /** Le métier (niveau 4) a-t-il des compétences opérationnelles (niveau 5) ? */
    @Query("select count(c) > 0 from CompetenceOperationnelle c where c.parent.id = :id")
    boolean existsByMetierId(@Param("id") UUID id);

    @Query("select c from CompetenceOperationnelle c order by c.nom")
    List<CompetenceOperationnelle> findOperationnelles();
}
