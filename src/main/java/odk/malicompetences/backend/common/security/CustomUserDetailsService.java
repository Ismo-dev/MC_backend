package odk.malicompetences.backend.common.security;

import odk.malicompetences.backend.permission.service.PermissionService;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import odk.malicompetences.backend.utilisateur.service.RoleEffectif;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Charge le compte à chaque requête authentifiée. Autorités accordées :
 * <ul>
 *   <li>{@code ROLE_<rôle effectif>} — profil du compte ;</li>
 *   <li>chaque permission atomique effective sous son code officiel (ex. {@code need:create_manage}),
 *       utilisable avec {@code hasAuthority('…')}. Une délégation ou révocation s'applique à la requête suivante.</li>
 * </ul>
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;
    private final RoleEffectif roleEffectif;
    private final PermissionService permissionService;

    public CustomUserDetailsService(UtilisateurRepository utilisateurRepository, RoleEffectif roleEffectif,
                                    PermissionService permissionService) {
        this.utilisateurRepository = utilisateurRepository;
        this.roleEffectif = roleEffectif;
        this.permissionService = permissionService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findById(UUID.fromString(username))
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));

        List<GrantedAuthority> autorites = new ArrayList<>();
        autorites.add(new SimpleGrantedAuthority("ROLE_" + roleEffectif.de(utilisateur).name()));
        permissionService.effectives(utilisateur)
                .forEach(p -> autorites.add(new SimpleGrantedAuthority(p.code())));

        return User.builder()
                .username(utilisateur.getId().toString())
                .password(utilisateur.getPasswordHash())
                .disabled(!utilisateur.isActif())
                .authorities(autorites)
                .build();
    }
}
