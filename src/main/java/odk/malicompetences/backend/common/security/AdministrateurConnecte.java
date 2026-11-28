package odk.malicompetences.backend.common.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Paramètre {@code boolean} de controller : vrai si le compte connecté relève de l'administration nationale. */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface AdministrateurConnecte {
}
