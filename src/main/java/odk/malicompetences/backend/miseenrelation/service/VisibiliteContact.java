package odk.malicompetences.backend.miseenrelation.service;

import odk.malicompetences.backend.miseenrelation.entity.StatutContact;
import odk.malicompetences.backend.miseenrelation.repository.DemandeMiseEnRelationRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Identité d'un talent vue par une organisation (cahier des charges v2.0, §4.5) : tant que le talent n'a pas
 * accepté une demande de mise en relation, l'organisation ne voit qu'un pseudonyme stable, jamais son nom ni ses
 * coordonnées.
 */
@Component
public class VisibiliteContact {

    private final DemandeMiseEnRelationRepository demandes;

    public VisibiliteContact(DemandeMiseEnRelationRepository demandes) {
        this.demandes = demandes;
    }

    /** Pseudonyme stable d'un talent : « Profil- » suivi des 8 premiers caractères de son identifiant. */
    public static String pseudo(UUID citoyenId) {
        return citoyenId == null ? null : "Profil-" + citoyenId.toString().substring(0, 8);
    }

    /** Le talent a-t-il accepté une demande de mise en relation de ce compte ? */
    public boolean contactAccepte(UUID demandeurId, UUID citoyenId) {
        return demandeurId != null && citoyenId != null
                && demandes.existsByDemandeur_IdAndDestinataire_IdAndStatut(demandeurId, citoyenId, StatutContact.ACCEPTEE);
    }
}
