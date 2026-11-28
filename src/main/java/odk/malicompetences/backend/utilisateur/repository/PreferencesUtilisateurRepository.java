package odk.malicompetences.backend.utilisateur.repository;

import odk.malicompetences.backend.utilisateur.entity.PreferencesUtilisateur;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PreferencesUtilisateurRepository
        extends JpaRepository<PreferencesUtilisateur, UUID> {
}
