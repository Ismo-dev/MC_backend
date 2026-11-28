package odk.malicompetences.backend.competence.repository;

import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.Query;

import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface CitoyenCompetenceRepository
        extends JpaRepository<CitoyenCompetence, UUID> {

    List<CitoyenCompetence> findByCitoyenId(UUID citoyenId);

    boolean existsByCitoyenIdAndEtatNot(UUID citoyenId, EtatCompetence etat);

    List<CitoyenCompetence> findByEtat(EtatCompetence etat);

    /** Identifiants des citoyens ayant au moins une compétence dans ce secteur = branche DOME de niveau 1 (ciblage des opportunités). */
    @Query("""
            select distinct cc.citoyen.id from CitoyenCompetence cc join cc.competence c
              left join c.parent p1 left join p1.parent p2 left join p2.parent p3 left join p3.parent p4
            where (c.niveau = 4 and p3.id = :secteurId) or (c.niveau = 5 and p4.id = :secteurId)
            """)
    List<UUID> citoyensDuSecteur(@Param("secteurId") UUID secteurId);

    /** Validations arrivées à échéance (passage en A_REVALIDER). */
    List<CitoyenCompetence> findByEtatAndValideJusquauBefore(EtatCompetence etat, LocalDate date);

    boolean existsByCompetence_Id(UUID competenceId);

    boolean existsByCitoyenIdAndCompetenceId(
            UUID citoyenId,
            UUID competenceId
    );

    java.util.Optional<CitoyenCompetence> findByCitoyenIdAndCompetenceId(
            UUID citoyenId, UUID competenceId
    );
}