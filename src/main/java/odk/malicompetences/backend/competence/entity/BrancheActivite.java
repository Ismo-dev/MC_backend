package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * DOME niveau 1 : branche d'activités de la NAEMA révisée (26 branches, code sur 2 chiffres, ex. « 12 » TRANSPORTS).
 * C'est le « secteur d'activité » de l'application (ciblage des opportunités, filtres, indicateurs).
 */
@Entity
@DiscriminatorValue("1")
public class BrancheActivite extends DomeNode {
    @Override
    public int niveauDome() {
        return 1;
    }
}
