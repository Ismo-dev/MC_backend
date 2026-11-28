package odk.malicompetences.backend.opportunite.repository;

import odk.malicompetences.backend.opportunite.entity.TypeOpportunite;

import odk.malicompetences.backend.opportunite.entity.Opportunite;
import odk.malicompetences.backend.opportunite.entity.StatutOpportunite;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportuniteRepository extends JpaRepository<Opportunite, UUID> {

    /**
     * Annonces visibles filtrées (cahier des charges v2.0, §4.6 : ciblage par région et secteur). Une annonce
     * nationale (sans région) ou sans secteur visé reste dans les résultats de tout filtre région / secteur.
     */
    @Query("""
            select o from Opportunite o left join o.region r left join o.secteur s
            where o.statut = :statut
              and (o.dateExpiration is null or o.dateExpiration >= :aujourdHui)
              and (:regionId is null or r is null or r.id = :regionId)
              and (:secteurId is null or s is null or s.id = :secteurId)
              and (:type is null or o.type = :type)
            order by o.datePublication desc
            """)
    List<Opportunite> findVisiblesFiltrees(
            @Param("statut") StatutOpportunite statut,
            @Param("aujourdHui") LocalDate aujourdHui,
            @Param("regionId") UUID regionId,
            @Param("secteurId") UUID secteurId,
            @Param("type") TypeOpportunite type
    );

    /** Annonces publiées arrivées à expiration (archivage automatique). */
    List<Opportunite> findByStatutAndDateExpirationBefore(StatutOpportunite statut, LocalDate date);

    /** Annonces gérées par un partenaire habilité (opportunity:publish). */
    List<Opportunite> findByPublieeParId(UUID publieeParId);

    @Query("""
            select o from Opportunite o
            where o.statut = :statut
              and (o.dateExpiration is null or o.dateExpiration >= :aujourdHui)
            order by o.datePublication desc
            """)
    List<Opportunite> findVisibles(
            @Param("statut") StatutOpportunite statut,
            @Param("aujourdHui") LocalDate aujourdHui
    );

    @Query("""
            select o from Opportunite o
            where o.id = :id
              and o.statut = :statut
              and (o.dateExpiration is null or o.dateExpiration >= :aujourdHui)
            """)
    Optional<Opportunite> findVisibleById(
            @Param("id") UUID id,
            @Param("statut") StatutOpportunite statut,
            @Param("aujourdHui") LocalDate aujourdHui
    );
}
