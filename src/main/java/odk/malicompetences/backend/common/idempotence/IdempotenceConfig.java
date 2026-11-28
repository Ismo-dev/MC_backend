package odk.malicompetences.backend.common.idempotence;

import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;

@Configuration
public class IdempotenceConfig {

    private final RequeteIdempotenteRepository repository;

    public IdempotenceConfig(RequeteIdempotenteRepository repository) {
        this.repository = repository;
    }

    /** Juste après la chaîne de sécurité : le compte connecté est connu. */
    @Bean
    FilterRegistrationBean<IdempotenceFilter> idempotence() {
        FilterRegistrationBean<IdempotenceFilter> enregistrement = new FilterRegistrationBean<>(new IdempotenceFilter(repository));
        enregistrement.addUrlPatterns("/api/*");
        enregistrement.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER + 10);
        enregistrement.setName("idempotence");
        return enregistrement;
    }

    /** Les réponses mémorisées sont gardées 24 h. */
    @Scheduled(cron = "${app.idempotence.purge-cron:0 45 * * * *}")
    void purger() {
        repository.purger(LocalDateTime.now().minusHours(24));
    }
}
