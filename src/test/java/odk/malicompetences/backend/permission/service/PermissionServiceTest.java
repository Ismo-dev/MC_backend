package odk.malicompetences.backend.permission.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.centre.repository.CentreRepository;
import odk.malicompetences.backend.evaluateur.entity.EvaluateurCentre;
import odk.malicompetences.backend.evaluateur.repository.EvaluateurCentreRepository;
import odk.malicompetences.backend.organisation.entity.Organisation;
import odk.malicompetences.backend.organisation.entity.StatutOrganisation;
import odk.malicompetences.backend.organisation.repository.OrganisationRepository;
import odk.malicompetences.backend.permission.entity.PermissionAccordee;
import odk.malicompetences.backend.permission.repository.PermissionAccordeeRepository;
import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.service.RoleEffectif;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static odk.malicompetences.backend.permission.entity.CodePermission.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PermissionServiceTest {

    private PermissionAccordeeRepository accordees;
    private UtilisateurRepository utilisateurs;
    private OrganisationRepository organisations;
    private EvaluateurCentreRepository evaluateurs;
    private RoleEffectif roleEffectif;
    private AuditLogService audit;
    private PermissionService service;

    private final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        accordees = mock(PermissionAccordeeRepository.class);
        utilisateurs = mock(UtilisateurRepository.class);
        organisations = mock(OrganisationRepository.class);
        evaluateurs = mock(EvaluateurCentreRepository.class);
        roleEffectif = mock(RoleEffectif.class);
        audit = mock(AuditLogService.class);
        when(roleEffectif.de(any())).thenAnswer(i -> ((Utilisateur) i.getArgument(0)).getRole());
        when(accordees.save(any())).thenAnswer(i -> i.getArgument(0));
        service = new PermissionService(accordees, utilisateurs, organisations, mock(CentreRepository.class),
                evaluateurs, roleEffectif, audit);
    }

    private Utilisateur compte(Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(UUID.randomUUID());
        u.setRole(role);
        when(utilisateurs.findById(u.getId())).thenReturn(Optional.of(u));
        return u;
    }

    private Organisation organisation(UUID id, StatutOrganisation statut) {
        Organisation o = new Organisation();
        o.setId(id);
        o.setStatut(statut);
        when(organisations.findById(id)).thenReturn(Optional.of(o));
        return o;
    }

    // ---------- permissions effectives

    @Test
    void unCitoyenAPourSocleSonPasseportEtLaRechercheDeProximite() {
        assertEquals(EnumSet.of(PROFILE_MANAGE_OWN, TALENT_SEARCH_PROXIMITY), service.effectives(compte(Role.CITOYEN)));
    }

    @Test
    void uneOrganisationGereSesBesoins() {
        assertTrue(service.effectives(compte(Role.ORGANISATION)).contains(NEED_CREATE_MANAGE));
        assertFalse(service.effectives(compte(Role.ORGANISATION)).contains(OPPORTUNITY_PUBLISH));
    }

    @Test
    void unCompteDesactiveNAAucunePermission() {
        Utilisateur u = compte(Role.SUPER_ADMIN);
        u.setActif(false);
        assertTrue(service.effectives(u).isEmpty());
    }

    @Test
    void unCitoyenDesigneEvaluateurDansUnCentreObtientSkillEvaluate() {
        Utilisateur u = compte(Role.CITOYEN);
        when(evaluateurs.findByCitoyenIdAndActifTrue(u.getId())).thenReturn(List.of(new EvaluateurCentre()));
        assertTrue(service.effectives(u).contains(SKILL_EVALUATE));
    }

    @Test
    void uneDelegationEnVigueurSAjouteAuSocle() {
        Utilisateur u = compte(Role.ORGANISATION);
        PermissionAccordee publication = new PermissionAccordee();
        publication.setPermission(OPPORTUNITY_PUBLISH);
        when(accordees.findByUtilisateurIdAndRevoqueeLeIsNull(u.getId())).thenReturn(List.of(publication));
        assertTrue(service.effectives(u).contains(OPPORTUNITY_PUBLISH));
    }

    @Test
    void uneDelegationRattacheeAUneOrganisationSuspendueNeDonneRien() {
        Utilisateur u = compte(Role.ORGANISATION);
        organisation(u.getId(), StatutOrganisation.SUSPENDUE);
        PermissionAccordee cohorte = new PermissionAccordee();
        cohorte.setPermission(COHORT_BULK_IMPORT);
        cohorte.setOrganisationId(u.getId());
        when(accordees.findByUtilisateurIdAndRevoqueeLeIsNull(u.getId())).thenReturn(List.of(cohorte));
        assertFalse(service.effectives(u).contains(COHORT_BULK_IMPORT));
    }

    // ---------- délégation

    @Test
    void lesPermissionsQuiDecoulentDuProfilNeSAccordentPas() {
        Utilisateur u = compte(Role.CITOYEN);
        for (var p : List.of(PROFILE_MANAGE_OWN, NEED_CREATE_MANAGE, SKILL_EVALUATE)) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.accorder(u.getId(), p, null, null, null, adminId, true));
        }
        verify(accordees, never()).save(any());
    }

    @Test
    void seulUnSuperAdminDelegueSystemAccreditOrg() {
        Utilisateur u = compte(Role.ADMIN);
        assertThrows(AccessDeniedException.class,
                () -> service.accorder(u.getId(), SYSTEM_ACCREDIT_ORG, null, null, null, adminId, false));
        assertDoesNotThrow(() -> service.accorder(u.getId(), SYSTEM_ACCREDIT_ORG, null, null, null, adminId, true));
    }

    @Test
    void lImportParCohorteExigeUneOrganisationAccreditee() {
        Utilisateur u = compte(Role.ORGANISATION);
        assertThrows(IllegalArgumentException.class,
                () -> service.accorder(u.getId(), COHORT_BULK_IMPORT, null, null, null, adminId, false));
        organisation(u.getId(), StatutOrganisation.EN_ATTENTE);
        assertThrows(IllegalStateException.class,
                () -> service.accorder(u.getId(), COHORT_BULK_IMPORT, u.getId(), null, null, adminId, false));
        organisation(u.getId(), StatutOrganisation.APPROUVEE);
        PermissionAccordee a = service.accorder(u.getId(), COHORT_BULK_IMPORT, u.getId(), null, " Projet pilote ", adminId, false);
        assertEquals(u.getId(), a.getOrganisationId());
        assertEquals("Projet pilote", a.getMotif());
        assertEquals(adminId, a.getAccordeeParId());
        assertNotNull(a.getAccordeeLe());
        verify(audit).enregistrer(anyString(), anyString(), any(), anyString());
    }

    @Test
    void unePermissionDOrganisationVaAuCompteDeCetteOrganisation() {
        Utilisateur u = compte(Role.ORGANISATION);
        UUID autreOrganisation = UUID.randomUUID();
        organisation(autreOrganisation, StatutOrganisation.APPROUVEE);
        assertThrows(IllegalArgumentException.class,
                () -> service.accorder(u.getId(), COHORT_BULK_IMPORT, autreOrganisation, null, null, adminId, false));
    }

    @Test
    void uneMemePermissionNEstPasAccordeeDeuxFois() {
        Utilisateur u = compte(Role.CITOYEN);
        when(accordees.existsByUtilisateurIdAndPermissionAndRevoqueeLeIsNull(u.getId(), AGENT_ASSISTED_SIGNUP)).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.accorder(u.getId(), AGENT_ASSISTED_SIGNUP, null, null, null, adminId, false));
    }

    @Test
    void laRevocationConserveLHistorique() {
        PermissionAccordee a = new PermissionAccordee();
        a.setId(UUID.randomUUID());
        a.setUtilisateurId(UUID.randomUUID());
        a.setPermission(ANALYTICS_VIEW_MACRO);
        when(accordees.findById(a.getId())).thenReturn(Optional.of(a));

        service.revoquer(a.getId(), adminId, false);

        assertFalse(a.estActive());
        assertEquals(adminId, a.getRevoqueeParId());
        verify(accordees, never()).delete(any());
        assertThrows(IllegalStateException.class, () -> service.revoquer(a.getId(), adminId, false));
    }

    @Test
    void seulUnSuperAdminRevoqueSystemAccreditOrg() {
        PermissionAccordee a = new PermissionAccordee();
        a.setId(UUID.randomUUID());
        a.setPermission(SYSTEM_ACCREDIT_ORG);
        a.setAccordeeLe(LocalDateTime.now());
        when(accordees.findById(a.getId())).thenReturn(Optional.of(a));
        assertThrows(AccessDeniedException.class, () -> service.revoquer(a.getId(), adminId, false));
    }
}
