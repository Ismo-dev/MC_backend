package odk.malicompetences.backend.besoin.repository;

import odk.malicompetences.backend.besoin.entity.BesoinCompetence;
import odk.malicompetences.backend.besoin.entity.StatutBesoin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BesoinCompetenceRepository extends JpaRepository<BesoinCompetence, UUID> {
    List<BesoinCompetence> findByBesoinId(UUID besoinId);

    List<BesoinCompetence> findByBesoin_Statut(StatutBesoin statut);
    boolean existsByCompetence_Id(UUID competenceId);
}