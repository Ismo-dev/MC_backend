package odk.malicompetences.backend.common.config;

import odk.malicompetences.backend.utilisateur.entity.Role;
import odk.malicompetences.backend.utilisateur.entity.Utilisateur;
import odk.malicompetences.backend.utilisateur.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class InsererSuperAdmin {

    private static final Logger log = LoggerFactory.getLogger(InsererSuperAdmin.class);

    @Bean
    CommandLineRunner initDatabase(UtilisateurRepository utilisateurRepository,
                                   @Value("${SUPER_ADMIN_PASSWORD:}") String motDePasseConfigure,
                                   @Value("${SUPER_ADMIN_EMAIL:superadmin@mail.com}") String emailConfigure,
                                   @Value("${SUPER_ADMIN_TELEPHONE:+22390909090}") String telephoneConfigure,
                                   org.springframework.core.env.Environment environnement) {
        return args -> {
            // On vérifie si un admin existe déjà pour éviter les doublons
            if (!utilisateurRepository.existsByRole(Role.SUPER_ADMIN)) {
                boolean motDePasseAbsent = motDePasseConfigure == null || motDePasseConfigure.isBlank();
                if (motDePasseAbsent && environnement.acceptsProfiles(org.springframework.core.env.Profiles.of("prod"))) {
                    log.error("SUPER_ADMIN_PASSWORD est obligatoire en production : aucun super administrateur créé.");
                    return;
                }
                PasswordEncoder passwordEncoder =  new BCryptPasswordEncoder();

                Utilisateur utilisateur = new Utilisateur();
                utilisateur.setRole(Role.SUPER_ADMIN);
                utilisateur.setTelephone(telephoneConfigure);
                utilisateur.setEmail(emailConfigure);
                // Mot de passe lu dans la variable SUPER_ADMIN_PASSWORD (plus de mot de passe écrit dans le code).
                String motDePasse = motDePasseConfigure;
                if (motDePasse == null || motDePasse.isBlank()) {
                    motDePasse = java.util.UUID.randomUUID().toString().substring(0, 12);
                    log.warn("SUPER_ADMIN_PASSWORD absent : mot de passe provisoire du super administrateur = {} (à changer)", motDePasse);
                }
                utilisateur.setPasswordHash(passwordEncoder.encode(motDePasse));
                // Compte de service : téléphone et email considérés comme vérifiés, aucun code OTP demandé.
                utilisateur.setTelephoneVerifieLe(java.time.LocalDateTime.now());
                utilisateur.setEmailVerifieLe(java.time.LocalDateTime.now());
                utilisateurRepository.save(utilisateur);

                log.info("Administrateur par défaut créé.");
            } else {
                log.info("Un administrateur existe déjà.");
                marquerVerifies(utilisateurRepository);
            }
        };
    }

    /** Un super administrateur créé avant ce marquage, ou resté non vérifié, est marqué vérifié (téléphone et email). */
    private static void marquerVerifies(UtilisateurRepository utilisateurRepository) {
        java.time.LocalDateTime maintenant = java.time.LocalDateTime.now();
        for (Utilisateur admin : utilisateurRepository.findAllByRole(Role.SUPER_ADMIN)) {
            boolean modifie = false;
            if (admin.getTelephone() != null && admin.getTelephoneVerifieLe() == null) {
                admin.setTelephoneVerifieLe(maintenant);
                modifie = true;
            }
            if (admin.getEmail() != null && admin.getEmailVerifieLe() == null) {
                admin.setEmailVerifieLe(maintenant);
                modifie = true;
            }
            if (modifie) {
                utilisateurRepository.save(admin);
                log.info("Super administrateur marqué comme vérifié.");
            }
        }
    }
}
