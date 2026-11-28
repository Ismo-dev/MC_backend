package odk.malicompetences.backend.common.config;

import odk.malicompetences.backend.common.security.SessionArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/** Résolution des paramètres de session des controllers (@UtilisateurConnecte, @AdministrateurConnecte). */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final SessionArgumentResolver session;

    public WebMvcConfig(SessionArgumentResolver session) {
        this.session = session;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(session);
    }
}
