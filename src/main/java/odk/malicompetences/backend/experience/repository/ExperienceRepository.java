package odk.malicompetences.backend.experience.repository;

import odk.malicompetences.backend.experience.entity.Experience;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExperienceRepository
        extends JpaRepository<Experience, UUID> {

    List<Experience> findByCitoyenId(UUID citoyenId);
}