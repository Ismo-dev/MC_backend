package odk.malicompetences.backend.territoire.repository;

import odk.malicompetences.backend.territoire.entity.Commune;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CommuneRepository extends JpaRepository<Commune, UUID> {

    List<Commune> findByRegionId(UUID regionId);
}
