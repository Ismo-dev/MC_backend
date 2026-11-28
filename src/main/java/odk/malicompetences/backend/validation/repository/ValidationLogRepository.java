package odk.malicompetences.backend.validation.repository;

import odk.malicompetences.backend.validation.entity.ValidationLog;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Accès au journal de validation : AJOUT ET LECTURE SEULEMENT. Ce repository n'étend volontairement pas
 * JpaRepository : aucune méthode de modification ni de suppression n'existe (vérifié par un test).
 */
public interface ValidationLogRepository extends Repository<ValidationLog, UUID> {

    ValidationLog save(ValidationLog entree);

    /** Historique d'une compétence, du plus ancien au plus récent. */
    List<ValidationLog> findByCitoyenCompetenceIdOrderByCreeLeAsc(UUID citoyenCompetenceId);
}
