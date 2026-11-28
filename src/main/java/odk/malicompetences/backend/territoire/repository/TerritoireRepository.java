package odk.malicompetences.backend.territoire.repository;

import odk.malicompetences.backend.territoire.entity.NiveauTerritoire;
import odk.malicompetences.backend.territoire.entity.Territoire;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TerritoireRepository extends JpaRepository<Territoire, UUID> {
    java.util.Optional<Territoire> findByCodeStable(String codeStable);
    java.util.List<Territoire> findAllByNiveau(NiveauTerritoire niveau);
    long countByNiveau(NiveauTerritoire niveau);
    java.util.List<Territoire> findAllByParent_IdAndNiveau(java.util.UUID parentId, NiveauTerritoire niveau);
    java.util.List<Territoire> findAllByNiveauNot(NiveauTerritoire niveau);
}