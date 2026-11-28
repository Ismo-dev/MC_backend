package odk.malicompetences.backend.validation.repository;

import odk.malicompetences.backend.validation.entity.ValidationLog;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.CrudRepository;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Traçabilité immuable (cahier des charges v2.0, §4.3) : ce test échoue si quelqu'un ajoute un jour un moyen
 * de modifier ou de supprimer une entrée du journal de validation.
 */
class ValidationLogImmuableTest {

    @Test
    void leRepositoryNExposeNiModificationNiSuppression() {
        assertFalse(CrudRepository.class.isAssignableFrom(ValidationLogRepository.class),
                "Le journal ne doit pas hériter de CrudRepository/JpaRepository (delete, deleteAll…)");
        List<String> interdites = Arrays.stream(ValidationLogRepository.class.getMethods())
                .map(Method::getName)
                .filter(n -> {
                    String m = n.toLowerCase(Locale.ROOT);
                    return m.startsWith("delete") || m.startsWith("remove") || m.startsWith("update")
                            || m.contains("modif") || m.contains("supprim");
                })
                .toList();
        assertTrue(interdites.isEmpty(), "Méthodes interdites sur le journal : " + interdites);
    }

    @Test
    void lEntiteEstImmuablePourHibernate() {
        assertNotNull(ValidationLog.class.getAnnotation(Immutable.class));
    }

    @Test
    void uneEntreeNeSeModifiePasApresCreation() {
        // Aucun setter public : une entrée ne se crée que par la fabrique, avec toutes ses valeurs.
        boolean setter = Arrays.stream(ValidationLog.class.getMethods()).anyMatch(m -> m.getName().startsWith("set"));
        assertFalse(setter);
    }
}
