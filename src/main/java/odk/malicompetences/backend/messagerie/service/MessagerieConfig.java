package odk.malicompetences.backend.messagerie.service;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(MessagerieProperties.class)
public class MessagerieConfig {

    @Bean
    CanauxMessagerie canauxMessagerie(MessagerieProperties config) {
        return new CanauxMessagerie(config);
    }
}
