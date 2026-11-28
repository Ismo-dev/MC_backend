package odk.malicompetences.backend.competence.repository;

import odk.malicompetences.backend.competence.entity.Metier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Métiers / emplois (DOME niveau 4) : parent = sous-famille (3), puis famille (2), puis branche (1, le « secteur »). */
public interface MetierRepository extends JpaRepository<Metier, UUID> {

    @Query("select count(m) > 0 from Metier m where m.parent.parent.parent.id = :id")
    boolean existsBySecteurActiviteId(@Param("id") UUID id);

    /** Recherche pour la consultation publique : secteur et/ou fragment du nom, tous deux facultatifs. */
    @Query("""
            select m from Metier m left join m.parent sf left join sf.parent f
            where (:secteurId is null or f.parent.id = :secteurId)
              and (:q is null or lower(m.nom) like lower(concat('%', :q, '%')))
            order by m.nom
            """)
    List<Metier> rechercher(@Param("secteurId") UUID secteurId, @Param("q") String q);
}
