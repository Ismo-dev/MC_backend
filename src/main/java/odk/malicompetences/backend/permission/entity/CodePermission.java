package odk.malicompetences.backend.permission.entity;

import java.util.Arrays;
import java.util.Optional;

/**
 * Les 10 permissions atomiques du cahier des charges v2.0 (§3). Le {@link #code()} est la valeur exacte du
 * document ; c'est aussi l'autorité Spring Security utilisée dans {@code @PreAuthorize("hasAuthority('…')")}.
 */
public enum CodePermission {

    PROFILE_MANAGE_OWN("profile:manage_own", false),
    TALENT_SEARCH_PROXIMITY("talent:search_proximity", true),
    COHORT_BULK_IMPORT("cohort:bulk_import", true),
    NEED_CREATE_MANAGE("need:create_manage", false),
    SKILL_EVALUATE("skill:evaluate", false),
    TEST_MANAGE_BANK("test:manage_bank", true),
    OPPORTUNITY_PUBLISH("opportunity:publish", true),
    ANALYTICS_VIEW_MACRO("analytics:view_macro", true),
    AGENT_ASSISTED_SIGNUP("agent:assisted_signup", true),
    SYSTEM_ACCREDIT_ORG("system:accredit_org", true);

    private final String code;
    /**
     * Faux pour les permissions qui découlent du profil lui-même (passeport citoyen, profil organisation,
     * désignation d'évaluateur) : elles ne s'accordent pas à la main.
     */
    private final boolean delegable;

    CodePermission(String code, boolean delegable) {
        this.code = code;
        this.delegable = delegable;
    }

    public String code() {
        return code;
    }

    public boolean delegable() {
        return delegable;
    }

    public static Optional<CodePermission> depuisCode(String code) {
        return Arrays.stream(values()).filter(p -> p.code.equals(code)).findFirst();
    }
}
