package odk.malicompetences.backend.admin.dto;

/** Compteurs du tableau de bord d'administration. */
public record AdminDashboardResponse(
        long citoyens,
        long organisations,
        long validations,
        long tests,
        long besoins,
        long misesEnRelation
) {}
