package odk.malicompetences.backend.competence.repository;

import odk.malicompetences.backend.competence.entity.FicheMetier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FicheMetierRepository extends JpaRepository<FicheMetier, UUID> {
}
