package odk.malicompetences.backend.auth.mapper;

import odk.malicompetences.backend.auth.dto.InscriptionAssisteeRequest;
import odk.malicompetences.backend.auth.dto.RegisterRequest;
import odk.malicompetences.backend.utilisateur.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class EnrolementMapper {

    /** Personne enrôlée par un agent : un citoyen, conditions acceptées, sans mot de passe (activation par code). */
    public RegisterRequest inscription(InscriptionAssisteeRequest r) {
        return new RegisterRequest(r.telephone(), r.email(), null, Role.CITOYEN,
                r.nom(), r.prenom(), r.sexe(), null, r.communeId(), null, null, null, Boolean.TRUE);
    }
}
