package odk.malicompetences.backend.common.idempotence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Réponse mémorisée d'une requête envoyée avec un en-tête Idempotency-Key (statut null = en cours). */
@Entity
@Table(name = "requete_idempotente")
@Getter
@Setter
@NoArgsConstructor
public class RequeteIdempotente {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 10)
    private String methode;

    @Column(nullable = false)
    private String chemin;

    /** SHA-256 de la méthode, du chemin et du corps : une même clé ne sert qu'à une même requête. */
    @Column(nullable = false, length = 64)
    private String empreinte;

    @Column(name = "statut_http")
    private Integer statutHttp;

    @Column(name = "type_contenu", length = 100)
    private String typeContenu;

    /** longtext en base (une réponse JSON peut dépasser 64 Ko). */
    @Column(name = "reponse", length = org.hibernate.Length.LONG32)
    private String reponse;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;
}
