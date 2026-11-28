package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.dto.EnrolementAssisteResponse;
import odk.malicompetences.backend.auth.dto.InscriptionAssisteeRequest;
import odk.malicompetences.backend.auth.mapper.EnrolementMapper;
import odk.malicompetences.backend.common.security.Acces;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Enrôlement assisté (agent:assisted_signup) au nom de l'agent connecté. */
@Service
public class EnrolementAgentService {

    private final EnrolementAssisteService enrolement;
    private final EnrolementMapper mapper;

    public EnrolementAgentService(EnrolementAssisteService enrolement, EnrolementMapper mapper) {
        this.enrolement = enrolement;
        this.mapper = mapper;
    }

    public EnrolementAssisteResponse inscrire(InscriptionAssisteeRequest request) {
        return enrolement.enroler(mapper.inscription(request), agent());
    }

    public EnrolementAssisteResponse confirmer(UUID utilisateurId, String code) {
        return enrolement.confirmer(utilisateurId, code, agent(), Acces.estAdministrateur());
    }

    public EnrolementAssisteResponse renvoyer(UUID utilisateurId) {
        return enrolement.renvoyer(utilisateurId, agent(), Acces.estAdministrateur());
    }

    private static UUID agent() {
        return Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identifiant utilisateur invalide."));
    }
}
