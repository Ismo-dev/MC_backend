package odk.malicompetences.backend.citoyen.repository;

import odk.malicompetences.backend.citoyen.entity.Citoyen;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CitoyenRepository extends JpaRepository<Citoyen, UUID>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Citoyen> {

    /** Citoyens domiciliés dans une commune (alerte des opportunités locales). */
    java.util.List<Citoyen> findByCommune_Id(UUID communeId);

    /** Citoyens domiciliés dans une région. */
    java.util.List<Citoyen> findByCommune_Region_Id(UUID regionId);

    /** Le fichier demandé est-il la photo de profil de ce citoyen ? */
    boolean existsByIdAndPhotoUrl(java.util.UUID id, String photoUrl);
}
