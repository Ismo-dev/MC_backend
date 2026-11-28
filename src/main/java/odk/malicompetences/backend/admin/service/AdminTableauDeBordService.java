package odk.malicompetences.backend.admin.service;

import odk.malicompetences.backend.admin.dto.AdminDashboardResponse;
import odk.malicompetences.backend.admin.dto.CitoyenAdminResponse;
import odk.malicompetences.backend.admin.dto.CompetenceAdminResponse;
import odk.malicompetences.backend.admin.mapper.AdminMapper;
import odk.malicompetences.backend.besoin.repository.BesoinRepository;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.competence.repository.CompetenceRepository;
import odk.malicompetences.backend.miseenrelation.repository.DemandeMiseEnRelationRepository;
import odk.malicompetences.backend.organisation.service.OrganisationService;
import odk.malicompetences.backend.testnumerique.repository.TestNumeriqueRepository;
import odk.malicompetences.backend.validation.service.ValidationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Compteurs et listes de consultation de l'administration. */
@Service
@Transactional(readOnly = true)
public class AdminTableauDeBordService {

    private final CitoyenRepository citoyens;
    private final OrganisationService organisations;
    private final ValidationService validations;
    private final TestNumeriqueRepository tests;
    private final BesoinRepository besoins;
    private final DemandeMiseEnRelationRepository demandes;
    private final CompetenceRepository competences;
    private final AdminMapper mapper;

    public AdminTableauDeBordService(CitoyenRepository citoyens, OrganisationService organisations,
                                     ValidationService validations, TestNumeriqueRepository tests,
                                     BesoinRepository besoins, DemandeMiseEnRelationRepository demandes,
                                     CompetenceRepository competences, AdminMapper mapper) {
        this.citoyens = citoyens;
        this.organisations = organisations;
        this.validations = validations;
        this.tests = tests;
        this.besoins = besoins;
        this.demandes = demandes;
        this.competences = competences;
        this.mapper = mapper;
    }

    public AdminDashboardResponse tableauDeBord() {
        return new AdminDashboardResponse(citoyens.count(), organisations.compterToutes(), validations.compterToutes(),
                tests.count(), besoins.count(), demandes.count());
    }

    public List<CitoyenAdminResponse> citoyens() {
        return citoyens.findAll().stream().map(mapper::citoyen).toList();
    }

    public List<CompetenceAdminResponse> competences() {
        return competences.findAll().stream().map(mapper::competence).toList();
    }
}
