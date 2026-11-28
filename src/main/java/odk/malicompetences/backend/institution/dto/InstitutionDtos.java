package odk.malicompetences.backend.institution.dto;

import odk.malicompetences.backend.institution.entity.MesureTerritoriale;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Indicateurs Skills-Gap : espace Institution, vue d'administration et portail public (v2.0 §1 et §4.6). */
public final class InstitutionDtos {

    private InstitutionDtos() {
    }

    public record InstitutionDashboard(
            UUID competenceId, LocalDate periodeDebut, LocalDate periodeFin,
            long cellulesVisibles, long cellulesMasquees,
            List<InstitutionIndicateurResponse> competencesEnTension
    ) {}

    public record CompetenceOption(UUID id, String nom) {}

    public record PeriodeOption(LocalDate debut, LocalDate fin) {}

    public record TerritoireIndicateursResponse(
            UUID competenceId, LocalDate periodeDebut, LocalDate periodeFin, MesureTerritoriale mesure,
            List<InstitutionIndicateurResponse> items
    ) {}

    /** {@code competenceId}/{@code competenceNom} : le nœud DOME de la ligne (noms gardés pour les clients existants). */
    public record LigneSkillsGap(UUID competenceId, String competenceNom, UUID regionId, String regionCode,
                                 String regionNom, int offre, int demande, int ecart, int niveauDome, String codeDome) {}

    public record SkillsGapCalcule(LocalDateTime calculeLe, String criteres, String limites, List<LigneSkillsGap> lignes) {}

    /** Une ligne de la statistique publique nationale ; offre, demande et écart sont nuls si la cellule est masquée. */
    public record StatistiquePublique(UUID noeudId, String code, String nom, int niveau, Integer offre, Integer demande,
                                      Integer ecart, String statutConfidentialite) {}

    public record StatistiquesPubliques(LocalDateTime calculeLe, int niveau, UUID parentId, int seuil, String criteres,
                                        String limites, List<StatistiquePublique> lignes) {}

    /** Fichier CSV prêt à télécharger. */
    public record FichierCsv(String nom, byte[] contenu) {}
}
