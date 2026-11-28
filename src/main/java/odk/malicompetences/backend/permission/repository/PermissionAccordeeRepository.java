package odk.malicompetences.backend.permission.repository;

import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.permission.entity.PermissionAccordee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PermissionAccordeeRepository extends JpaRepository<PermissionAccordee, UUID> {

    /** Permissions encore en vigueur pour un compte. */
    List<PermissionAccordee> findByUtilisateurIdAndRevoqueeLeIsNull(UUID utilisateurId);

    /** Historique complet (actives et révoquées), les plus récentes d'abord. */
    List<PermissionAccordee> findByUtilisateurIdOrderByAccordeeLeDesc(UUID utilisateurId);

    boolean existsByUtilisateurIdAndPermissionAndRevoqueeLeIsNull(UUID utilisateurId, CodePermission permission);
}
