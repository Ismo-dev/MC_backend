package odk.malicompetences.backend.competence.repository;

import odk.malicompetences.backend.competence.entity.BrancheActivite;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BrancheActiviteRepository
        extends JpaRepository<BrancheActivite, UUID> {
}