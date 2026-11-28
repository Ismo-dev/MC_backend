package odk.malicompetences.backend.opportunite.repository;

import odk.malicompetences.backend.opportunite.entity.CategorieOpportunite;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CategorieOpportuniteRepository
        extends JpaRepository<CategorieOpportunite, UUID> {
}