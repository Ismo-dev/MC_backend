package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.competence.mapper.DomeMapper;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.FicheMetierRequest;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.FicheMetierResponse;
import odk.malicompetences.backend.competence.entity.FicheMetier;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.repository.DomeNodeRepository;
import odk.malicompetences.backend.competence.repository.FicheMetierRepository;
import odk.malicompetences.backend.competence.repository.MetierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/** Fiches emploi / métier du DOME : consultation publique (fiches publiées) et saisie par l'administration. */
@Service
@Transactional
public class FicheMetierService {

    private final FicheMetierRepository fiches;
    private final MetierRepository metiers;
    private final DomeNodeRepository noeuds;

    public FicheMetierService(FicheMetierRepository fiches, MetierRepository metiers, DomeNodeRepository noeuds) {
        this.fiches = fiches;
        this.metiers = metiers;
        this.noeuds = noeuds;
    }

    /** Fiche d'un métier désigné par son code DOME (8 chiffres) ; une fiche non publiée n'est lue que par l'administration. */
    @Transactional(readOnly = true)
    public FicheMetierResponse lire(String codeDome, boolean administration) {
        Metier metier = noeuds.findByCode(codeDome == null ? null : codeDome.trim())
                .filter(n -> n instanceof Metier).map(n -> (Metier) n)
                .orElseThrow(FicheMetierService::introuvable);
        FicheMetier fiche = fiches.findById(metier.getId())
                .filter(f -> f.isPubliee() || administration)
                .orElseThrow(FicheMetierService::introuvable);
        return DomeMapper.ficheMetierResponse(metier, fiche);
    }

    /** Crée ou remplace la fiche d'un métier (niveau 4). */
    public FicheMetierResponse enregistrer(UUID metierId, FicheMetierRequest r) {
        Metier metier = metiers.findById(metierId)
                .orElseThrow(() -> new ResourceNotFoundException("Métier / emploi (niveau 4) introuvable."));
        FicheMetier fiche = ficheDe(metier);
        fiche.setCodeRoame(propre(r.codeRoame()));
        fiche.setDifferentesAppellations(propre(r.differentesAppellations()));
        fiche.setANePasConfondre(propre(r.aNePasConfondre()));
        fiche.setDefinition(propre(r.definition()));
        fiche.setConditionsGeneralesExercice(propre(r.conditionsGeneralesExercice()));
        fiche.setConditionsAccesMetier(propre(r.conditionsAccesMetier()));
        fiche.setSavoir(propre(r.savoir()));
        fiche.setTachesPrincipales(propre(r.tachesPrincipales()));
        fiche.setCompetencesAssociees(propre(r.competencesAssociees()));
        fiche.setCapacitesLieesEmploi(propre(r.capacitesLieesEmploi()));
        fiche.setActivitesSpecifiques(propre(r.activitesSpecifiques()));
        fiche.setLieuxExercice(propre(r.lieuxExercice()));
        fiche.setConditionsParticulieresTravail(propre(r.conditionsParticulieresTravail()));
        fiche.setMoyensExercice(propre(r.moyensExercice()));
        fiche.setPubliee(Boolean.TRUE.equals(r.publiee()));
        return DomeMapper.ficheMetierResponse(metier, sauver(metier, fiche));
    }

    /** Fiche existante du métier, ou nouvelle fiche vide (non publiée) rattachée à lui. */
    FicheMetier ficheDe(Metier metier) {
        return (metier.getId() == null ? java.util.Optional.<FicheMetier>empty() : fiches.findById(metier.getId()))
                .orElseGet(() -> {
                    FicheMetier f = new FicheMetier();
                    f.setMetier(metier);
                    return f;
                });
    }

    FicheMetier sauver(Metier metier, FicheMetier fiche) {
        fiche.setModifieeLe(LocalDateTime.now());
        if (fiche.getDefinition() != null && (metier.getDescription() == null || metier.getDescription().isBlank())) {
            metier.setDescription(fiche.getDefinition());
        }
        return fiches.save(fiche);
    }

    static String propre(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private static ResourceNotFoundException introuvable() {
        return new ResourceNotFoundException("Fiche emploi / métier introuvable.");
    }

    /** Lecture publique ; l'administration voit aussi les fiches non publiées. */
    @Transactional(readOnly = true)
    public FicheMetierResponse lire(String codeDome) {
        return lire(codeDome, odk.malicompetences.backend.common.security.Acces.estAdministrateur());
    }
}
