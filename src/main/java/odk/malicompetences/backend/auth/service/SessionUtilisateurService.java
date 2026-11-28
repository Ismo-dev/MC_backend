package odk.malicompetences.backend.auth.service;

import odk.malicompetences.backend.auth.dto.SessionUtilisateur;
import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.common.security.Acces;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.service.RoleEffectif;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Session du compte connecté : rôle effectif et permissions atomiques en vigueur. */
@Service
@Transactional(readOnly = true)
public class SessionUtilisateurService {

    private final UtilisateurRepository utilisateurs;
    private final RoleEffectif roleEffectif;

    public SessionUtilisateurService(UtilisateurRepository utilisateurs, RoleEffectif roleEffectif) {
        this.utilisateurs = utilisateurs;
        this.roleEffectif = roleEffectif;
    }

    public SessionUtilisateur session() {
        UUID id = Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identité de session invalide."));
        Utilisateur user = utilisateurs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<String> permissions = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> !a.startsWith("ROLE_"))
                .sorted()
                .toList();
        return new SessionUtilisateur(user.getId(), roleEffectif.de(user).name(), user.isActif(), permissions);
    }
}
