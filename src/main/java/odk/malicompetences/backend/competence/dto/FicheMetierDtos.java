package odk.malicompetences.backend.competence.dto;

import jakarta.validation.constraints.Size;
import odk.malicompetences.backend.competence.dto.DomeDtos.Etape;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.entity.FicheMetier;
import odk.malicompetences.backend.competence.entity.Metier;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Fiche emploi / métier du DOME et import du référentiel. */
public final class FicheMetierDtos {

    private FicheMetierDtos() {
    }

    /** Rubriques d'une fiche (toutes facultatives). */
    public record FicheMetierRequest(
            @Size(max = 20) String codeRoame,
            String differentesAppellations,
            String aNePasConfondre,
            String definition,
            String conditionsGeneralesExercice,
            String conditionsAccesMetier,
            String savoir,
            String tachesPrincipales,
            String competencesAssociees,
            String capacitesLieesEmploi,
            String activitesSpecifiques,
            String lieuxExercice,
            String conditionsParticulieresTravail,
            String moyensExercice,
            Boolean publiee
    ) {
    }

    /** Fiche avec l'identification du métier et son rattachement (branche, famille, sous-famille). */
    public record FicheMetierResponse(
            UUID metierId, String codeDome, String intitule, List<Etape> rattachement,
            String codeRoame, String differentesAppellations, String aNePasConfondre,
            String definition, String conditionsGeneralesExercice, String conditionsAccesMetier,
            String savoir, String tachesPrincipales, String competencesAssociees, String capacitesLieesEmploi,
            String activitesSpecifiques, String lieuxExercice, String conditionsParticulieresTravail,
            String moyensExercice, boolean publiee, LocalDateTime modifieeLe
    ) {
    }

    /** Compte rendu d'un import du référentiel DOME. */
    public record RapportImportDome(boolean simulation, int lignes, int crees, int misAJour, int fiches,
                                    List<ErreurImport> erreurs) {
    }

    public record ErreurImport(int ligne, String code, String message) {
    }
}
