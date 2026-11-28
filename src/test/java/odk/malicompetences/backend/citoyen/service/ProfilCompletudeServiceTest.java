package odk.malicompetences.backend.citoyen.service;

import odk.malicompetences.backend.utilisateur.entity.Utilisateur;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.entity.Sexe;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.territoire.entity.Commune;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfilCompletudeServiceTest {

    private final CitoyenCompetenceRepository competences = mock(CitoyenCompetenceRepository.class);
    private final ProfilCompletudeService service = new ProfilCompletudeService(competences);

    private Citoyen profilComplet() {
        Citoyen citoyen = new Citoyen();
        citoyen.setId(UUID.randomUUID());
        citoyen.setUtilisateur(new Utilisateur());   // compte actif par défaut
        citoyen.setSexe(Sexe.HOMME);
        citoyen.setPhotoUrl("/api/v1/portfolio-medias/photo.jpg");
        citoyen.setCommune(mock(Commune.class));
        when(competences.existsByCitoyenIdAndEtatNot(citoyen.getId(), EtatCompetence.NON_VERIFIEE)).thenReturn(true);
        return citoyen;
    }

    @Test
    void unProfilCompletEstVisible() {
        Citoyen citoyen = profilComplet();

        assertTrue(service.estVisible(citoyen));
        assertDoesNotThrow(() -> service.exigerVisible(citoyen));
    }

    /** Compte désactivé, ou enrôlé par un agent/une cohorte sans avoir encore donné son consentement. */
    @Test
    void unCompteInactifEstInvisibleMemeAvecUnProfilComplet() {
        Citoyen citoyen = profilComplet();
        citoyen.getUtilisateur().setActif(false);

        assertFalse(service.estVisible(citoyen));
    }

    @Test
    void sansPhotoLeProfilEstInvisible() {
        Citoyen citoyen = profilComplet();
        citoyen.setPhotoUrl(null);

        assertFalse(service.estVisible(citoyen));
        verify(competences, never()).existsByCitoyenIdAndEtatNot(any(), any());
    }

    @Test
    void uneAdressePhotoVideNeComptePas() {
        Citoyen citoyen = profilComplet();
        citoyen.setPhotoUrl("   ");

        assertFalse(service.estVisible(citoyen));
    }

    @Test
    void sansSexeOuSansCommuneLeProfilEstInvisible() {
        Citoyen sansSexe = profilComplet();
        sansSexe.setSexe(null);
        Citoyen sansCommune = profilComplet();
        sansCommune.setCommune(null);

        assertFalse(service.estVisible(sansSexe));
        assertFalse(service.estVisible(sansCommune));
    }

    @Test
    void sansPremierePreuveLeProfilEstInvisibleEtIntrouvable() {
        Citoyen citoyen = profilComplet();
        when(competences.existsByCitoyenIdAndEtatNot(citoyen.getId(), EtatCompetence.NON_VERIFIEE)).thenReturn(false);

        assertFalse(service.estVisible(citoyen));
        assertThrows(ResourceNotFoundException.class, () -> service.exigerVisible(citoyen));
    }
}
