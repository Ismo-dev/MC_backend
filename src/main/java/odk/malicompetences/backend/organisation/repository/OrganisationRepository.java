package odk.malicompetences.backend.organisation.repository;

import odk.malicompetences.backend.organisation.entity.Organisation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrganisationRepository extends JpaRepository<Organisation, UUID> {
}