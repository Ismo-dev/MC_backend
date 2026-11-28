package odk.malicompetences.backend.talent.dto;

import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.entity.NiveauCompetence;

import java.util.List;
import java.util.UUID;

/** Recherche de proximité (cahier des charges v2.0, §4.4) : artisans et techniciens vérifiés près de chez soi. */
public final class ProximiteDtos {

    private ProximiteDtos() {
    }

    public record CompetenceVerifiee(UUID competenceId, String nom, EtatCompetence etat, NiveauCompetence niveau) {
    }

    /** Résultat de la liste : sans coordonnées (elles s'obtiennent par « contacter », tracé et limité). */
    public record ArtisanProche(UUID citoyenId, String prenom, String initialeNom, String quartier, boolean memeQuartier,
                                List<CompetenceVerifiee> competences) {
    }

    /** Coordonnées : l'artisan a consenti à être contacté en activant « Disponible pour prestations locales ». */
    public record ContactArtisan(UUID citoyenId, String nom, String prenom, String telephone, String commune,
                                 String quartier, int contactsRestantsAujourdhui) {
    }
}
