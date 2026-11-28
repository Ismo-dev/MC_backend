package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** DOME niveau 2 : famille professionnelle (code sur 4 chiffres, ex. « 1202 » TRANSPORTS ROUTIERS). */
@Entity
@DiscriminatorValue("2")
public class FamilleProfessionnelle extends DomeNode {
    @Override
    public int niveauDome() {
        return 2;
    }

    public BrancheActivite getBranche() {
        return parentDe(BrancheActivite.class);
    }
}
