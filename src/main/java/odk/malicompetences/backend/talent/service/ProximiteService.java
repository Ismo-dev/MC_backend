package odk.malicompetences.backend.talent.service;

import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.citoyen.repository.CitoyenRepository;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.competence.entity.CitoyenCompetence;
import odk.malicompetences.backend.competence.entity.EtatCompetence;
import odk.malicompetences.backend.competence.repository.CitoyenCompetenceRepository;
import odk.malicompetences.backend.miseenrelation.entity.ConsultationProfil;
import odk.malicompetences.backend.miseenrelation.repository.ConsultationProfilRepository;
import odk.malicompetences.backend.talent.dto.ProximiteDtos.ArtisanProche;
import odk.malicompetences.backend.talent.dto.ProximiteDtos.CompetenceVerifiee;
import odk.malicompetences.backend.talent.dto.ProximiteDtos.ContactArtisan;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Recherche de proximité (cahier des charges v2.0, §4.4, décision D4) : trouver un artisan ou technicien vérifié dans
 * sa commune ou son quartier pour un besoin urgent, et le contacter directement.
 * <ul>
 *   <li>Seuls apparaissent les talents ayant activé « Disponible pour prestations locales » (leur consentement),
 *       avec une compétence VALIDEE ou TESTEE.</li>
 *   <li>La liste ne montre ni nom complet ni numéro ; le numéro s'obtient par « contacter » : chaque consultation est
 *       tracée (le talent la voit dans l'historique de son profil) et limitée par jour.</li>
 * </ul>
 */
@Service
@Transactional
public class ProximiteService {

    static final Set<EtatCompetence> VERIFIEES = Set.of(EtatCompetence.VALIDEE, EtatCompetence.TESTEE);
    static final int MAX_RESULTATS = 30;

    private final CitoyenRepository citoyens;
    private final CitoyenCompetenceRepository competences;
    private final ConsultationProfilRepository consultations;
    private final UtilisateurRepository utilisateurs;
    private final int contactsParJour;

    public ProximiteService(CitoyenRepository citoyens, CitoyenCompetenceRepository competences,
                            ConsultationProfilRepository consultations, UtilisateurRepository utilisateurs,
                            @Value("${app.proximite.contacts-par-jour:20}") int contactsParJour) {
        this.citoyens = citoyens;
        this.competences = competences;
        this.consultations = consultations;
        this.utilisateurs = utilisateurs;
        this.contactsParJour = contactsParJour;
    }

    @Transactional(readOnly = true)
    public List<ArtisanProche> rechercher(UUID communeId, UUID quartierId, UUID domeId, UUID demandeurId) {
        if (communeId == null) {
            throw new IllegalArgumentException("La commune est obligatoire pour une recherche de proximité.");
        }
        Specification<Citoyen> critere = CriteresTalent.tous(
                (root, query, cb) -> cb.and(cb.isTrue(root.get("prestationsLocales")),
                        cb.isTrue(root.join("utilisateur").get("actif")),
                        cb.notEqual(root.get("id"), demandeurId)),
                CriteresTalent.commune(communeId),
                CriteresTalent.competence(domeId, null, VERIFIEES));
        return citoyens.findAll(critere, PageRequest.of(0, MAX_RESULTATS, Sort.by("id"))).getContent().stream()
                .map(c -> versResultat(c, quartierId, domeId))
                .filter(r -> !r.competences().isEmpty())
                .sorted(Comparator.comparing(ArtisanProche::memeQuartier).reversed()
                        .thenComparing(r -> r.competences().stream().noneMatch(v -> v.etat() == EtatCompetence.VALIDEE)))
                .toList();
    }

    /** Coordonnées d'un artisan de la liste : consultation tracée, au plus {@code contactsParJour} par 24 h. */
    public ContactArtisan contacter(UUID citoyenId, UUID demandeurId) {
        Citoyen c = citoyens.findById(citoyenId)
                .filter(Citoyen::isPrestationsLocales)
                .filter(x -> x.getUtilisateur().isActif())
                .filter(x -> competences.findByCitoyenId(x.getId()).stream().anyMatch(cc -> VERIFIEES.contains(cc.getEtat())))
                .orElseThrow(() -> new ResourceNotFoundException("Artisan introuvable ou indisponible pour des prestations locales."));
        long deja = consultations.countByUtilisateurIdAndDateConsultationAfter(demandeurId, LocalDateTime.now().minusHours(24));
        if (deja >= contactsParJour) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Limite de " + contactsParJour + " contacts par jour atteinte. Réessayez demain.");
        }
        Utilisateur demandeur = utilisateurs.findById(demandeurId)
                .orElseThrow(() -> new ResourceNotFoundException("Compte introuvable."));
        ConsultationProfil trace = new ConsultationProfil();
        trace.setUtilisateur(demandeur);
        trace.setCitoyen(c);
        trace.setDateConsultation(LocalDateTime.now());
        consultations.save(trace);
        return new ContactArtisan(c.getId(), c.getNom(), c.getPrenom(), c.getUtilisateur().getTelephone(),
                c.getCommune() == null ? null : c.getCommune().getNom(),
                c.getQuartierVillage() == null ? null : c.getQuartierVillage().getNom(),
                (int) Math.max(0, contactsParJour - deja - 1));
    }

    private ArtisanProche versResultat(Citoyen c, UUID quartierId, UUID domeId) {
        List<CompetenceVerifiee> verifiees = competences.findByCitoyenId(c.getId()).stream()
                .filter(cc -> VERIFIEES.contains(cc.getEtat()))
                .filter(cc -> domeId == null || sousNoeud(cc, domeId))
                .map(cc -> new CompetenceVerifiee(cc.getCompetence().getId(), cc.getCompetence().getNom(), cc.getEtat(),
                        cc.getNiveauValide() != null ? cc.getNiveauValide() : cc.getNiveau()))
                .toList();
        String nom = c.getNom() == null || c.getNom().isBlank() ? "" : c.getNom().substring(0, 1) + ".";
        boolean memeQuartier = quartierId != null && c.getQuartierVillage() != null && quartierId.equals(c.getQuartierVillage().getId());
        return new ArtisanProche(c.getId(), c.getPrenom(), nom,
                c.getQuartierVillage() == null ? null : c.getQuartierVillage().getNom(), memeQuartier, verifiees);
    }

    private static boolean sousNoeud(CitoyenCompetence cc, UUID domeId) {
        for (int niveau = 1; niveau <= 5; niveau++) {
            var a = cc.getCompetence().ancetre(niveau);
            if (a != null && a.getId().equals(domeId)) return true;
        }
        return false;
    }
}
