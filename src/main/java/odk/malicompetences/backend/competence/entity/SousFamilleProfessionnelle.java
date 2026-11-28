package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** DOME niveau 3 : sous-famille professionnelle (code sur 6 chiffres, ex. « 120201 » TRANSPORTS ROUTIERS DE PASSAGERS). */
@Entity
@DiscriminatorValue("3")
public class SousFamilleProfessionnelle extends DomeNode {
    @Override
    public int niveauDome() {
        return 3;
    }

    public FamilleProfessionnelle getFamille() {
        return parentDe(FamilleProfessionnelle.class);
    }
}
