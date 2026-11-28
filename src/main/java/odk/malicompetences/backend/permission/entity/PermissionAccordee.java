package odk.malicompetences.backend.permission.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Permission déléguée explicitement à un compte (cahier des charges v2.0, §3), éventuellement rattachée
 * à une Organisation ou à un Centre. Jamais supprimée : la révocation date la fin du droit.
 */
@Entity
@Table(name = "permission_accordee")
@Getter
@Setter
@NoArgsConstructor
public class PermissionAccordee {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;

    @Convert(converter = CodePermissionConverter.class)
    @Column(name = "permission_code", nullable = false, length = 40)
    private CodePermission permission;

    @Column(name = "organisation_id")
    private UUID organisationId;

    @Column(name = "centre_id")
    private UUID centreId;

    @Column(length = 500)
    private String motif;

    @Column(name = "accordee_par_id", nullable = false)
    private UUID accordeeParId;

    @Column(name = "accordee_le", nullable = false)
    private LocalDateTime accordeeLe;

    @Column(name = "revoquee_par_id")
    private UUID revoqueeParId;

    @Column(name = "revoquee_le")
    private LocalDateTime revoqueeLe;

    public boolean estActive() {
        return revoqueeLe == null;
    }
}
