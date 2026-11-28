package odk.malicompetences.backend.cohorte.service;

import odk.malicompetences.backend.cohorte.dto.CohorteDtos.CohorteResponse;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.MembreResponse;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.ParametresCohorte;
import odk.malicompetences.backend.cohorte.dto.CohorteDtos.RapportImport;
import odk.malicompetences.backend.cohorte.mapper.CohorteMapper;
import odk.malicompetences.backend.cohorte.repository.CohorteMembreRepository;
import odk.malicompetences.backend.cohorte.repository.CohorteRepository;
import odk.malicompetences.backend.common.security.Acces;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Cohortes vues par l'organisation connectée (toutes pour l'administration nationale) : import, consultation,
 * relance des codes d'activation.
 */
@Service
public class CohorteService {

    static final String MODELE_CSV = "telephone;nom;prenom;email;niveau\n"
            + "+22370000001;Traoré;Aminata;;INTERMEDIAIRE\n"
            + "76000002;Diarra;Seydou;seydou@exemple.ml;\n";

    private final ImportCohorteService imports;
    private final CohorteRepository cohortes;
    private final CohorteMembreRepository membres;
    private final CohorteMapper mapper;

    public CohorteService(ImportCohorteService imports, CohorteRepository cohortes, CohorteMembreRepository membres,
                          CohorteMapper mapper) {
        this.imports = imports;
        this.cohortes = cohortes;
        this.membres = membres;
        this.mapper = mapper;
    }

    /** {@code simulation} : contrôle le fichier sans rien enregistrer. */
    public RapportImport importer(MultipartFile fichier, ParametresCohorte parametres, boolean simulation) {
        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException("Le fichier de la cohorte est vide.");
        }
        try (InputStream contenu = fichier.getInputStream()) {
            return imports.importer(moi(), parametres, fichier.getOriginalFilename(), contenu, simulation);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier de cohorte impossible.", e);
        }
    }

    /** Modèle à remplir (CSV « ; », UTF-8 avec BOM pour Excel). */
    public byte[] modeleCsv() {
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] texte = MODELE_CSV.getBytes(StandardCharsets.UTF_8);
        byte[] contenu = new byte[bom.length + texte.length];
        System.arraycopy(bom, 0, contenu, 0, bom.length);
        System.arraycopy(texte, 0, contenu, bom.length, texte.length);
        return contenu;
    }

    @Transactional(readOnly = true)
    public List<CohorteResponse> lister() {
        var liste = Acces.estAdministrateur()
                ? cohortes.findAllByOrderByImporteeLeDesc()
                : cohortes.findByOrganisationIdOrderByImporteeLeDesc(moi());
        return liste.stream().map(mapper::cohorte).toList();
    }

    @Transactional(readOnly = true)
    public List<MembreResponse> membres(UUID cohorteId) {
        imports.cohorteAccessible(cohorteId, moi(), Acces.estAdministrateur());
        return membres.findByCohorteIdOrderByLigneAsc(cohorteId).stream().map(mapper::membre).toList();
    }

    /** Nouveau code d'activation pour un membre qui n'a pas encore activé son compte. */
    public void renvoyerCodeActivation(UUID cohorteId, UUID citoyenId) {
        imports.renvoyerCodeActivation(cohorteId, citoyenId, moi(), Acces.estAdministrateur());
    }

    private static UUID moi() {
        return Acces.utilisateurId().orElseThrow(() -> new AccessDeniedException("Identité de session invalide."));
    }
}
