package odk.malicompetences.backend.territoire.service;

import odk.malicompetences.backend.territoire.mapper.QuartierVillageMapper;

import odk.malicompetences.backend.common.exception.ResourceNotFoundException;
import odk.malicompetences.backend.territoire.dto.QuartierVillageDtos.QuartierVillageResponse;
import odk.malicompetences.backend.territoire.entity.Commune;
import odk.malicompetences.backend.territoire.entity.QuartierVillage;
import odk.malicompetences.backend.territoire.entity.StatutLocalite;
import odk.malicompetences.backend.territoire.entity.TypeLocalite;
import odk.malicompetences.backend.territoire.repository.CommuneRepository;
import odk.malicompetences.backend.territoire.repository.QuartierVillageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Quartiers et villages (cahier des charges v2.0, §2.2). L'administration tient le référentiel ; un citoyen propose
 * le sien quand il manque : il peut s'y rattacher aussitôt, mais l'entrée n'est visible de tous qu'une fois validée.
 */
@Service
@Transactional
public class QuartierVillageService {

    private final QuartierVillageRepository repository;
    private final CommuneRepository communes;

    public QuartierVillageService(QuartierVillageRepository repository, CommuneRepository communes) {
        this.repository = repository;
        this.communes = communes;
    }

    @Transactional(readOnly = true)
    public List<QuartierVillageResponse> listerValides(UUID communeId) {
        return repository.findByCommuneIdAndStatutOrderByNomAsc(communeId, StatutLocalite.VALIDE).stream()
                .map(QuartierVillageMapper::quartierVillageResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<QuartierVillageResponse> propositions() {
        return repository.findByStatutOrderByCreeLeAsc(StatutLocalite.PROPOSE).stream()
                .map(QuartierVillageMapper::quartierVillageResponse).toList();
    }

    /** Administration : entrée directement VALIDE ; citoyen : proposition (PROPOSE). */
    public QuartierVillageResponse ajouter(UUID communeId, String nom, TypeLocalite type, UUID auteurId, boolean administration) {
        Commune commune = communes.findById(communeId).orElseThrow(() -> new ResourceNotFoundException("Commune introuvable."));
        String propre = nom.trim().replaceAll("\\s+", " ");
        if (repository.existsByCommuneIdAndNomIgnoreCase(communeId, propre)) {
            throw new IllegalStateException("« " + propre + " » existe déjà (ou est déjà proposé) dans cette commune.");
        }
        QuartierVillage q = new QuartierVillage();
        q.setCommune(commune);
        q.setNom(propre);
        q.setType(type);
        q.setStatut(administration ? StatutLocalite.VALIDE : StatutLocalite.PROPOSE);
        q.setProposeParId(administration ? null : auteurId);
        q.setCreeLe(LocalDateTime.now());
        return QuartierVillageMapper.quartierVillageResponse(repository.save(q));
    }

    /** Administration : valider ou refuser une proposition, en corrigeant éventuellement son nom. */
    public QuartierVillageResponse decider(UUID id, StatutLocalite statut, String nom) {
        QuartierVillage q = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Quartier ou village introuvable."));
        if (statut == StatutLocalite.PROPOSE) {
            throw new IllegalArgumentException("La décision doit être VALIDE ou REFUSE.");
        }
        if (nom != null && !nom.isBlank()) {
            q.setNom(nom.trim().replaceAll("\\s+", " "));
        }
        q.setStatut(statut);
        return QuartierVillageMapper.quartierVillageResponse(repository.save(q));
    }

    /**
     * Quartier auquel un citoyen peut se rattacher : de sa commune, validé, ou proposé par lui-même (en attente).
     */
    @Transactional(readOnly = true)
    public QuartierVillage pourCitoyen(UUID quartierId, Commune communeDuCitoyen, UUID citoyenId) {
        QuartierVillage q = repository.findById(quartierId)
                .orElseThrow(() -> new IllegalArgumentException("Quartier ou village introuvable."));
        if (communeDuCitoyen == null || !q.getCommune().getId().equals(communeDuCitoyen.getId())) {
            throw new IllegalArgumentException("Ce quartier ou village n'appartient pas à votre commune.");
        }
        boolean saProposition = q.getStatut() == StatutLocalite.PROPOSE && citoyenId.equals(q.getProposeParId());
        if (q.getStatut() != StatutLocalite.VALIDE && !saProposition) {
            throw new IllegalArgumentException("Ce quartier ou village n'est pas (encore) au référentiel.");
        }
        return q;
    }
}
