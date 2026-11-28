package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** DOME niveau 5 : compétence opérationnelle (ex. « Dimensionner un parc de batteries »). Déclarable. */
@Entity
@DiscriminatorValue("5")
public class CompetenceOperationnelle extends Competence {

    @Override
    public int niveauDome() {
        return 5;
    }

    @Override
    public Metier getMetier() {
        return parentDe(Metier.class);
    }

    public void setMetier(Metier metier) {
        setParent(metier);
    }
}
