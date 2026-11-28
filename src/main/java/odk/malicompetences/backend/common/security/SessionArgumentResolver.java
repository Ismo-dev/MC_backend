package odk.malicompetences.backend.common.security;

import org.springframework.core.MethodParameter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.UUID;

/**
 * Fournit aux controllers l'identité du compte connecté ({@link UtilisateurConnecte}) et son statut
 * d'administrateur ({@link AdministrateurConnecte}) : les controllers n'ont plus à lire la session eux-mêmes.
 */
@Component
public class SessionArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        Class<?> type = parameter.getParameterType();
        return (parameter.hasParameterAnnotation(UtilisateurConnecte.class) && (type == UUID.class || type == String.class))
                || (parameter.hasParameterAnnotation(AdministrateurConnecte.class) && (type == boolean.class || type == Boolean.class));
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mav, NativeWebRequest request,
                                  WebDataBinderFactory binderFactory) {
        if (parameter.hasParameterAnnotation(AdministrateurConnecte.class)) {
            return Acces.estAdministrateur();
        }
        UUID id = Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identité de session invalide."));
        return parameter.getParameterType() == String.class ? id.toString() : id;
    }
}
