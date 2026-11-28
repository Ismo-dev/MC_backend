package odk.malicompetences.backend.competence.entity;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * DOME niveau 4 : métier / emploi (code sur 8 chiffres, ex. « 12020105 » LOGISTICIEN), décrit par une
 * {@link FicheMetier}. Déclarable.
 */
@Entity
@DiscriminatorValue("4")
public class Metier extends Competence {

    @Override
    public int niveauDome() {
        return 4;
    }

    @Override
    public Metier getMetier() {
        return this;
    }

    public SousFamilleProfessionnelle getSousFamille() {
        return parentDe(SousFamilleProfessionnelle.class);
    }
}
