package odk.malicompetences.backend.utilisateur.repository;

import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

public interface UtilisateurRepository
        extends JpaRepository<Utilisateur, UUID> {

    Optional<Utilisateur> findByTelephone(String telephone);

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByTelephone(String telephone);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    /** Comptes ayant ce rôle (marquage des super administrateurs comme vérifiés au démarrage). */
    java.util.List<Utilisateur> findAllByRole(Role role);

    /** Comptes actifs ayant ce rôle (protection du dernier super administrateur). */
    long countByRoleAndActifTrue(Role role);
}