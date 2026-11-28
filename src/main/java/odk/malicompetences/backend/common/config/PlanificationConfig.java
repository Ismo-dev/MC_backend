package odk.malicompetences.backend.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Active les tâches planifiées (désactivables avec {@code app.planification.enabled=false}, ex. en test). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "app.planification", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PlanificationConfig {
}
