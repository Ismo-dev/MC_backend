package odk.malicompetences.backend.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

import java.io.IOException;

/**
 * Consultation hors-ligne du référentiel (cahier des charges v2.0, §5 « mise en cache locale du référentiel DOME
 * et des communes ») : les lectures publiques du référentiel portent un ETag et un Cache-Control. Le mobile garde sa
 * copie, la revalide avec If-None-Match et reçoit 304 sans corps tant que rien n'a changé (sobriété « Low-Data »).
 */
@Configuration
public class CacheReferentielConfig {

    /** Lectures publiques du référentiel (compétences, secteurs, métiers, régions, communes, catégories). */
    static final String[] CHEMINS = {
            "/api/v1/competences", "/api/v1/competences/*",
            "/api/v1/secteurs-activite", "/api/v1/secteurs-activite/*",
            "/api/v1/metiers", "/api/v1/metiers/*",
            "/api/v1/dome/noeuds", "/api/v1/dome/noeuds/*",
            "/api/v1/regions", "/api/v1/regions/*", "/api/v1/regions/*/cercles",
            "/api/v1/communes", "/api/v1/communes/*", "/api/v1/communes/region/*", "/api/v1/communes/*/quartiers",
            "/api/v1/categories-opportunites", "/api/v1/categories-opportunites/*"
    };

    /** Une journée en cache, puis revalidation (304 si inchangé). */
    static final String CACHE_CONTROL = "public, max-age=86400, must-revalidate";

    @Bean
    FilterRegistrationBean<OncePerRequestFilter> cacheReferentiel() {
        OncePerRequestFilter filtre = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                // Posé avant la sécurité : Spring Security n'écrase pas un Cache-Control déjà présent.
                if ("GET".equals(request.getMethod())) {
                    response.setHeader("Cache-Control", CACHE_CONTROL);
                }
                chain.doFilter(request, response);
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> enregistrement = new FilterRegistrationBean<>(filtre);
        enregistrement.addUrlPatterns(CHEMINS);
        enregistrement.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        enregistrement.setName("cacheReferentiel");
        return enregistrement;
    }

    @Bean
    FilterRegistrationBean<ShallowEtagHeaderFilter> etagReferentiel() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> enregistrement = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        enregistrement.addUrlPatterns(CHEMINS);
        enregistrement.setOrder(Ordered.HIGHEST_PRECEDENCE + 11);
        enregistrement.setName("etagReferentiel");
        return enregistrement;
    }
}
