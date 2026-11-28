package odk.malicompetences.backend.common.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Paramètre de controller rempli avec l'identifiant du compte connecté ({@code UUID}, ou {@code String}).
 * Identité absente ou invalide : accès refusé (403). Voir {@link SessionArgumentResolver}.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface UtilisateurConnecte {
}
