package odk.malicompetences.backend.competence.repository;

import odk.malicompetences.backend.competence.entity.DomeNode;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DomeNodeRepository extends JpaRepository<DomeNode, UUID> {

    /** Racines (niveau 1) ou enfants d'un nœud, par code DOME puis par nom. */
    @Query("select n from DomeNode n where n.actif = true and ((:parentId is null and n.parent is null) or n.parent.id = :parentId) order by n.code, n.nom")
    List<DomeNode> enfants(@Param("parentId") UUID parentId);

    boolean existsByParentId(UUID parentId);

    /** Nœud de même nom sous le même parent (racines : parent vide). */
    @Query("select n from DomeNode n where lower(n.nom) = lower(:nom) and ((:parentId is null and n.parent is null) or n.parent.id = :parentId)")
    List<DomeNode> homonymes(@Param("parentId") UUID parentId, @Param("nom") String nom);

    /** Nœud portant ce code officiel DOME. */
    java.util.Optional<DomeNode> findByCode(String code);

    /** Autocomplétion : nom ou code contenant le texte, aux niveaux demandés. */
    @Query("""
            select n from DomeNode n
            where n.actif = true and n.niveau in :niveaux
              and (lower(n.nom) like lower(concat('%', :q, '%')) or lower(n.code) like lower(concat(:q, '%')))
            order by n.niveau, n.nom
            """)
    List<DomeNode> rechercher(@Param("q") String q, @Param("niveaux") Collection<Integer> niveaux, Pageable limite);

    /** Identifiants des nœuds déclarables (niveaux 4-5) sous une branche d'activités (niveau 1). */
    @Query("""
            select c.id from Competence c left join c.parent p1 left join p1.parent p2 left join p2.parent p3
              left join p3.parent p4
            where (c.niveau = 4 and p3.id = :brancheId) or (c.niveau = 5 and p4.id = :brancheId)
            """)
    List<UUID> declarablesDeLaBranche(@Param("brancheId") UUID brancheId);

    /** Nœuds actifs d'un niveau, par code puis par nom (listes des tableaux de bord). */
    List<DomeNode> findByNiveauAndActifTrueOrderByCodeAscNomAsc(Integer niveau);
}
