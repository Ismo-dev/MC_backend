package odk.malicompetences.backend.permission.service;

import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.utilisateur.entity.Role;

import java.util.EnumSet;
import java.util.Set;

import static odk.malicompetences.backend.permission.entity.CodePermission.*;

/**
 * Permissions du « compte socle » selon le profil (colonne « Attribution type » du cahier des charges v2.0, §3).
 * Les permissions supplémentaires sont déléguées une à une ({@link PermissionService#accorder}).
 */
public final class PermissionsParDefaut {

    private PermissionsParDefaut() {
    }

    public static Set<CodePermission> pour(Role role) {
        if (role == null) {
            return EnumSet.noneOf(CodePermission.class);
        }
        return switch (role) {
            // Tous les citoyens (socle) ; un évaluateur ou un administrateur de centre reste un citoyen.
            case CITOYEN, CENTRE_ADMIN -> EnumSet.of(PROFILE_MANAGE_OWN, TALENT_SEARCH_PROXIMITY);
            case EVALUATEUR -> EnumSet.of(PROFILE_MANAGE_OWN, TALENT_SEARCH_PROXIMITY, SKILL_EVALUATE);
            // Organisations, ministères, collectivités (TPE comprises pour la recherche de proximité).
            case ORGANISATION -> EnumSet.of(NEED_CREATE_MANAGE, TALENT_SEARCH_PROXIMITY);
            // Analystes ONEF, décideurs publics, PTF.
            case INSTITUTION -> EnumSet.of(ANALYTICS_VIEW_MACRO);
            // Agents de terrain (ANPE, APEJ, relais locaux).
            case AGENT_TERRAIN -> EnumSet.of(AGENT_ASSISTED_SIGNUP);
            // Administration nationale : tout, sauf ce qui est propre à un citoyen ou à une organisation,
            // et sauf la publication d'opportunités (réservée au SuperAdmin et aux partenaires habilités).
            case ADMIN -> EnumSet.of(TALENT_SEARCH_PROXIMITY, NEED_CREATE_MANAGE, SKILL_EVALUATE, TEST_MANAGE_BANK,
                    ANALYTICS_VIEW_MACRO, AGENT_ASSISTED_SIGNUP, SYSTEM_ACCREDIT_ORG);
            case SUPER_ADMIN -> EnumSet.of(TALENT_SEARCH_PROXIMITY, NEED_CREATE_MANAGE, SKILL_EVALUATE, TEST_MANAGE_BANK,
                    OPPORTUNITY_PUBLISH, ANALYTICS_VIEW_MACRO, AGENT_ASSISTED_SIGNUP, SYSTEM_ACCREDIT_ORG);
        };
    }
}
