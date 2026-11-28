package odk.malicompetences.backend.besoin.dto;

/** Tableau de bord de l'organisation connectée : statut et besoins par état. */
public record OrganisationDashboard(String statutOrganisation, long besoinsBrouillon, long besoinsOuverts,
                                    long besoinsClotures) {}
