package odk.malicompetences.backend.talent.repository;

import odk.malicompetences.backend.talent.entity.SuiviBesoinTalent;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SuiviBesoinTalentRepository extends JpaRepository<SuiviBesoinTalent, UUID> {

    List<SuiviBesoinTalent> findByBesoinId(UUID besoinId);
}
