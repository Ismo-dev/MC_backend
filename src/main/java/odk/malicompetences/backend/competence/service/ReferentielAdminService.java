package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.besoin.repository.BesoinCompetenceRepository;
import odk.malicompetences.backend.competence.dto.ReferentielAdminDtos.*;
import odk.malicompetences.backend.competence.entity.BrancheActivite;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.CompetenceOperationnelle;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.mapper.ReferentielAdminMapper;
import odk.malicompetences.backend.competence.repository.BrancheActiviteRepository;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.repository.CompetenceRepository;
import odk.malicompetences.backend.competence.repository.MetierRepository;
import odk.malicompetences.backend.testnumerique.repository.TestNumeriqueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Écrans hérités secteur / métier / compétence, traduits dans le DOME (décision D1) : un secteur est une branche
 * (niveau 1) ; un métier reçoit une famille et une sous-famille provisoires de même nom.
 */
@Service
@Transactional
public class ReferentielAdminService {

    private final BrancheActiviteRepository secteurs;
    private final MetierRepository metiers;
    private final CompetenceRepository competences;
    private final CitoyenCompetenceRepository citoyenCompetences;
    private final BesoinCompetenceRepository besoinCompetences;
    private final TestNumeriqueRepository tests;
    private final DomeService dome;
    private final AuditLogService audit;
    private final ReferentielAdminMapper mapper;

    public ReferentielAdminService(BrancheActiviteRepository secteurs, MetierRepository metiers,
                                   CompetenceRepository competences, CitoyenCompetenceRepository citoyenCompetences,
                                   BesoinCompetenceRepository besoinCompetences, TestNumeriqueRepository tests,
                                   DomeService dome, AuditLogService audit, ReferentielAdminMapper mapper) {
        this.secteurs = secteurs;
        this.metiers = metiers;
        this.competences = competences;
        this.citoyenCompetences = citoyenCompetences;
        this.besoinCompetences = besoinCompetences;
        this.tests = tests;
        this.dome = dome;
        this.audit = audit;
        this.mapper = mapper;
    }

    // ----- Secteurs (branches) -----

    @Transactional(readOnly = true)
    public List<SecteurResponse> secteurs() {
        return secteurs.findAll().stream().map(mapper::secteur).toList();
    }

    public SecteurResponse creerSecteur(SecteurRequest request) {
        BrancheActivite saved = dome.creerSecteurProvisoire(request.nom().trim(), request.description());
        audit.enregistrer("REFERENTIEL_SECTEUR_CREE", "BrancheActivite", saved.getId(), "SUCCESS");
        return mapper.secteur(saved);
    }

    public SecteurResponse modifierSecteur(UUID id, SecteurRequest request) {
        BrancheActivite secteur = secteur(id);
        secteur.setNom(request.nom().trim());
        secteur.setDescription(request.description());
        BrancheActivite saved = secteurs.save(secteur);
        audit.enregistrer("REFERENTIEL_SECTEUR_MODIFIE", "BrancheActivite", id, "SUCCESS");
        return mapper.secteur(saved);
    }

    public void supprimerSecteur(UUID id) {
        BrancheActivite secteur = secteur(id);
        if (metiers.existsBySecteurActiviteId(id)) {
            throw new IllegalStateException("Ce secteur est utilisé par un ou plusieurs métiers.");
        }
        dome.supprimerAvecParentVide(secteur);
        audit.enregistrer("REFERENTIEL_SECTEUR_SUPPRIME", "BrancheActivite", id, "SUCCESS");
    }

    // ----- Métiers -----

    @Transactional(readOnly = true)
    public List<MetierResponse> metiers() {
        return metiers.findAll().stream().map(mapper::metier).toList();
    }

    public MetierResponse creerMetier(MetierRequest request) {
        Metier saved = dome.creerMetierProvisoire(secteur(request.secteurId()), request.nom().trim(), request.description());
        audit.enregistrer("REFERENTIEL_METIER_CREE", "Metier", saved.getId(), "SUCCESS");
        return mapper.metier(saved);
    }

    public MetierResponse modifierMetier(UUID id, MetierRequest request) {
        Metier metier = metier(id);
        dome.deplacerMetierProvisoire(metier, secteur(request.secteurId()));
        metier.setNom(request.nom().trim());
        metier.setDescription(request.description());
        Metier saved = metiers.save(metier);
        audit.enregistrer("REFERENTIEL_METIER_MODIFIE", "Metier", id, "SUCCESS");
        return mapper.metier(saved);
    }

    public void supprimerMetier(UUID id) {
        Metier metier = metier(id);
        if (competences.existsByMetierId(id)) {
            throw new IllegalStateException("Ce métier est utilisé par une ou plusieurs compétences.");
        }
        dome.supprimerAvecParentVide(metier);
        audit.enregistrer("REFERENTIEL_METIER_SUPPRIME", "Metier", id, "SUCCESS");
    }

    // ----- Compétences opérationnelles -----

    @Transactional(readOnly = true)
    public List<CompetenceAdminResponse> competences() {
        return competences.findOperationnelles().stream().map(mapper::competence).toList();
    }

    public CompetenceAdminResponse creerCompetence(CompetenceAdminRequest request) {
        CompetenceOperationnelle competence = new CompetenceOperationnelle();
        mapper.remplir(competence, request, metier(request.metierId()));
        Competence saved = competences.save(competence);
        audit.enregistrer("REFERENTIEL_COMPETENCE_CREE", "Competence", saved.getId(), "SUCCESS");
        return mapper.competence(saved);
    }

    public CompetenceAdminResponse modifierCompetence(UUID id, CompetenceAdminRequest request) {
        CompetenceOperationnelle competence = competences.findById(id)
                .filter(c -> c instanceof CompetenceOperationnelle).map(c -> (CompetenceOperationnelle) c)
                .orElseThrow(() -> new IllegalArgumentException("Compétence introuvable."));
        mapper.remplir(competence, request, metier(request.metierId()));
        Competence saved = competences.save(competence);
        audit.enregistrer("REFERENTIEL_COMPETENCE_MODIFIE", "Competence", id, "SUCCESS");
        return mapper.competence(saved);
    }

    public void supprimerCompetence(UUID id) {
        Competence competence = competences.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Compétence introuvable."));
        if (citoyenCompetences.existsByCompetence_Id(id) || besoinCompetences.existsByCompetence_Id(id)
                || tests.existsByCompetence_Id(id)) {
            throw new IllegalStateException("Cette compétence est utilisée et ne peut pas être supprimée.");
        }
        competences.delete(competence);
        audit.enregistrer("REFERENTIEL_COMPETENCE_SUPPRIMEE", "Competence", id, "SUCCESS");
    }

    private BrancheActivite secteur(UUID id) {
        return secteurs.findById(id).orElseThrow(() -> new IllegalArgumentException("Secteur introuvable."));
    }

    private Metier metier(UUID id) {
        return metiers.findById(id).orElseThrow(() -> new IllegalArgumentException("Métier introuvable."));
    }
}
