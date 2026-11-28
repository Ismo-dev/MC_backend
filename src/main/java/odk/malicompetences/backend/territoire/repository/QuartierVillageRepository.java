package odk.malicompetences.backend.territoire.repository;

import odk.malicompetences.backend.territoire.entity.QuartierVillage;
import odk.malicompetences.backend.territoire.entity.StatutLocalite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuartierVillageRepository extends JpaRepository<QuartierVillage, UUID> {

    List<QuartierVillage> findByCommuneIdAndStatutOrderByNomAsc(UUID communeId, StatutLocalite statut);

    List<QuartierVillage> findByStatutOrderByCreeLeAsc(StatutLocalite statut);

    boolean existsByCommuneIdAndNomIgnoreCase(UUID communeId, String nom);
}
