package odk.malicompetences.backend.competence.service;

import odk.malicompetences.backend.audit.service.AuditLogService;
import odk.malicompetences.backend.common.fichier.LecteurTableur;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.ErreurImport;
import odk.malicompetences.backend.competence.dto.FicheMetierDtos.RapportImportDome;
import odk.malicompetences.backend.competence.entity.Competence;
import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.competence.entity.FicheMetier;
import odk.malicompetences.backend.competence.entity.Metier;
import odk.malicompetences.backend.competence.entity.ParcoursCompetence;
import odk.malicompetences.backend.competence.repository.DomeNodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.*;
import java.util.function.BiConsumer;

/**
 * Import du référentiel DOME officiel de l'ANPE (décision D1) depuis un fichier CSV ou Excel, sans code à écrire
 * à chaque livraison du fichier.
 * <p>
 * Une ligne par nœud : colonnes {@code code} et {@code intitule} obligatoires. Le niveau se déduit du code (2, 4, 6
 * ou 8 chiffres ; « métier-NN » pour une compétence opérationnelle) et le parent se retrouve par le préfixe du code,
 * dans le fichier ou dans la base. Un code déjà connu est mis à jour (nom, définition) : réimporter une nouvelle
 * version du DOME ne crée pas de doublon et ne casse aucune référence. Pour un métier (8 chiffres), les colonnes de
 * la fiche emploi / métier (mêmes rubriques que le portail domeanpe.ml) remplissent sa fiche.
 * <p>
 * Les lignes en erreur sont écartées et listées ; les autres sont importées. En simulation, rien n'est enregistré.
 */
@Service
@Transactional
public class ImportDomeService {

    static final int MAX_LIGNES = 20_000;

    /** Colonnes de la fiche : en-têtes acceptés (normalisés) et rubrique remplie. */
    private static final Map<String, BiConsumer<FicheMetier, String>> RUBRIQUES = new LinkedHashMap<>();

    static {
        RUBRIQUES.put("coderoame", FicheMetier::setCodeRoame);
        RUBRIQUES.put("differentesappellations", FicheMetier::setDifferentesAppellations);
        RUBRIQUES.put("appellations", FicheMetier::setDifferentesAppellations);
        RUBRIQUES.put("anepasconfondre", FicheMetier::setANePasConfondre);
        RUBRIQUES.put("definition", FicheMetier::setDefinition);
        RUBRIQUES.put("conditionsgeneraleexercice", FicheMetier::setConditionsGeneralesExercice);
        RUBRIQUES.put("conditionsgeneralesexercice", FicheMetier::setConditionsGeneralesExercice);
        RUBRIQUES.put("conditionsaccesmetier", FicheMetier::setConditionsAccesMetier);
        RUBRIQUES.put("savoir", FicheMetier::setSavoir);
        RUBRIQUES.put("tachesprincipalesrealisees", FicheMetier::setTachesPrincipales);
        RUBRIQUES.put("tachesprincipales", FicheMetier::setTachesPrincipales);
        RUBRIQUES.put("competencesassociees", FicheMetier::setCompetencesAssociees);
        RUBRIQUES.put("capaciteslieesemploi", FicheMetier::setCapacitesLieesEmploi);
        RUBRIQUES.put("activitesspecifiques", FicheMetier::setActivitesSpecifiques);
        RUBRIQUES.put("lieuxexercice", FicheMetier::setLieuxExercice);
        RUBRIQUES.put("conditionsparticulierestravail", FicheMetier::setConditionsParticulieresTravail);
        RUBRIQUES.put("moyensexercice", FicheMetier::setMoyensExercice);
    }

    public static final String MODELE_CSV = "code;intitule;definition;differentes_appellations;a_ne_pas_confondre;"
            + "conditions_generale_exercice;conditions_acces_metier;savoir;taches_principales_realisees;"
            + "competences_associees;capacites_liees_emploi;activites_specifiques;lieux_exercice;"
            + "conditions_particulieres_travail;moyens_exercice;code_roame;statut_publie;parcours\n"
            + "12;TRANSPORTS;;;;;;;;;;;;;;;;\n"
            + "1202;TRANSPORTS ROUTIERS;;;;;;;;;;;;;;;;\n"
            + "120201;TRANSPORTS ROUTIERS DE PASSAGERS;;;;;;;;;;;;;;;;\n"
            + "12020105;LOGISTICIEN;Organise et optimise les flux de marchandises.;Agent logistique;Magasinier;"
            + ";;;;;;;;;;;oui;\n"
            + "12020105-01;Planifier une tournée de livraison;;;;;;;;;;;;;;;;FORMEL,INFORMEL\n";

    private final DomeNodeRepository noeuds;
    private final FicheMetierService fiches;
    private final AuditLogService audit;

    public ImportDomeService(DomeNodeRepository noeuds, FicheMetierService fiches, AuditLogService audit) {
        this.noeuds = noeuds;
        this.fiches = fiches;
        this.audit = audit;
    }

    private record Ligne(int numero, String code, String intitule, List<String> rang) {
    }

    public RapportImportDome importer(String nomFichier, InputStream contenu, boolean simulation) {
        List<List<String>> tableau = LecteurTableur.lire(nomFichier, contenu);
        if (tableau.isEmpty() || tableau.get(0).stream().allMatch(String::isBlank)) {
            throw new IllegalArgumentException("Le fichier est vide : la première ligne doit contenir les en-têtes "
                    + "(au moins code ; intitule).");
        }
        Map<String, Integer> colonnes = LecteurTableur.colonnes(tableau.get(0));
        String colCode = colonnes.containsKey("code") ? "code" : colonnes.containsKey("codedome") ? "codedome" : null;
        String colIntitule = colonnes.containsKey("intitule") ? "intitule" : colonnes.containsKey("libelle") ? "libelle"
                : colonnes.containsKey("nom") ? "nom" : null;
        if (colCode == null || colIntitule == null) {
            throw new IllegalArgumentException("Colonnes obligatoires : code (ou code_dome) et intitule (ou libelle).");
        }
        List<Ligne> lignes = new ArrayList<>();
        for (int i = 1; i < tableau.size(); i++) {
            List<String> rang = tableau.get(i);
            if (rang.stream().allMatch(String::isBlank)) continue;
            if (lignes.size() >= MAX_LIGNES) {
                throw new IllegalArgumentException("Au plus " + MAX_LIGNES + " lignes par fichier.");
            }
            lignes.add(new Ligne(i + 1, LecteurTableur.valeur(rang, colonnes, colCode).replace(" ", ""),
                    LecteurTableur.valeur(rang, colonnes, colIntitule), rang));
        }
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("Le fichier ne contient aucune ligne.");
        }
        // Parents avant enfants : tri stable par niveau.
        lignes.sort(Comparator.comparingInt(l -> {
            int n = CodeDome.niveau(l.code());
            return n == 0 ? 9 : n;
        }));

        Map<String, DomeNode> traites = new HashMap<>();
        Set<String> nomsVus = new HashSet<>();
        List<ErreurImport> erreurs = new ArrayList<>();
        int crees = 0, misAJour = 0, nbFiches = 0;
        for (Ligne l : lignes) {
            try {
                int niveau = CodeDome.niveau(l.code());
                if (niveau == 0) {
                    throw new IllegalArgumentException("Code absent ou de forme inconnue (attendu 2, 4, 6 ou 8 chiffres, "
                            + "ou « code du métier-NN »).");
                }
                if (l.intitule().isBlank()) throw new IllegalArgumentException("Intitulé manquant.");
                if (traites.containsKey(l.code())) throw new IllegalArgumentException("Code en double dans le fichier.");
                DomeNode parent = null;
                if (niveau > 1) {
                    String codeParent = CodeDome.codeParent(l.code());
                    parent = traites.containsKey(codeParent) ? traites.get(codeParent)
                            : noeuds.findByCode(codeParent).orElse(null);
                    if (parent == null) {
                        throw new IllegalArgumentException("Parent « " + codeParent + " » absent du fichier et du référentiel.");
                    }
                }
                String nom = l.intitule().trim();
                String cleNom = (parent == null ? "" : parent.getCode()) + "|" + nom.toLowerCase(Locale.ROOT);
                if (!nomsVus.add(cleNom)) {
                    throw new IllegalArgumentException("Intitulé « " + nom + " » en double sous le même parent.");
                }
                Optional<DomeNode> existant = noeuds.findByCode(l.code());
                UUID idExistant = existant.map(DomeNode::getId).orElse(null);
                if (parent == null || parent.getId() != null) {   // parent enregistré (ou racine) : vérifier en base
                    UUID parentId = parent == null ? null : parent.getId();
                    boolean homonyme = noeuds.homonymes(parentId, nom).stream()
                            .anyMatch(n -> !n.getId().equals(idExistant));
                    if (homonyme) {
                        throw new IllegalArgumentException("Un autre nœud porte déjà l'intitulé « " + nom + " » sous ce parent.");
                    }
                }
                String definition = LecteurTableur.valeur(l.rang(), colonnes, "definition");
                String parcours = LecteurTableur.valeur(l.rang(), colonnes, "parcours");
                List<ParcoursCompetence> parcoursLus = parcours.isBlank() ? null : parcours(parcours);
                if (simulation) {
                    // Rien n'est modifié : un nœud nouveau reste en mémoire pour servir de parent aux lignes suivantes.
                    DomeNode n = existant.orElseGet(() -> {
                        DomeNode neuf = DomeService.instancier(niveau);
                        neuf.setCode(l.code());
                        return neuf;
                    });
                    traites.put(l.code(), n);
                    if (existant.isPresent()) misAJour++; else crees++;
                    if (niveau == 4 && aDesRubriques(l.rang(), colonnes)) nbFiches++;
                    continue;
                }
                DomeNode n = existant.orElseGet(() -> DomeService.instancier(niveau));
                n.setCode(l.code());
                n.setNom(nom);
                n.setParent(parent);
                n.setActif(true);
                if (!definition.isBlank()) n.setDescription(definition);
                if (n instanceof Competence c && parcoursLus != null) c.setParcoursAutorises(parcoursLus);
                n = noeuds.save(n);
                traites.put(l.code(), n);
                if (existant.isPresent()) misAJour++; else crees++;
                if (n instanceof Metier m && remplirFiche(m, l.rang(), colonnes)) nbFiches++;
            } catch (IllegalArgumentException e) {
                erreurs.add(new ErreurImport(l.numero(), l.code(), e.getMessage()));
            }
        }
        erreurs.sort(Comparator.comparingInt(ErreurImport::ligne));
        if (!simulation) {
            audit.enregistrer("DOME_IMPORTE", "DomeNode", null, "SUCCESS");
        }
        return new RapportImportDome(simulation, lignes.size(), crees, misAJour, nbFiches, erreurs);
    }

    private static boolean aDesRubriques(List<String> rang, Map<String, Integer> colonnes) {
        return RUBRIQUES.keySet().stream().anyMatch(c -> !LecteurTableur.valeur(rang, colonnes, c).isBlank());
    }

    /** Remplit la fiche d'un métier à partir des colonnes présentes ; false si aucune rubrique n'est renseignée. */
    private boolean remplirFiche(Metier m, List<String> rang, Map<String, Integer> colonnes) {
        Map<BiConsumer<FicheMetier, String>, String> valeurs = new LinkedHashMap<>();
        RUBRIQUES.forEach((colonne, rubrique) -> {
            String v = LecteurTableur.valeur(rang, colonnes, colonne);
            if (!v.isBlank()) valeurs.put(rubrique, v);
        });
        if (valeurs.isEmpty()) return false;
        FicheMetier fiche = fiches.ficheDe(m);
        valeurs.forEach((rubrique, v) -> rubrique.accept(fiche, v));
        String statut = LecteurTableur.valeur(rang, colonnes, colonnes.containsKey("statutpublie") ? "statutpublie" : "publiee");
        fiche.setPubliee(statut.isBlank() || Set.of("oui", "true", "1", "publie", "publiee", "vrai", "o")
                .contains(LecteurTableur.cle(statut)));
        fiches.sauver(m, fiche);
        return true;
    }

    private static List<ParcoursCompetence> parcours(String valeur) {
        List<ParcoursCompetence> liste = new ArrayList<>();
        for (String p : valeur.split("[,;/ ]+")) {
            if (p.isBlank()) continue;
            try {
                liste.add(ParcoursCompetence.valueOf(p.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Parcours « " + p + " » inconnu (FORMEL ou INFORMEL).");
            }
        }
        return liste;
    }

    /** Import d'un fichier reçu par l'API (CSV ou .xlsx). */
    public RapportImportDome importer(org.springframework.web.multipart.MultipartFile fichier, boolean simulation) {
        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException("Aucun fichier reçu.");
        }
        try (java.io.InputStream contenu = fichier.getInputStream()) {
            return importer(fichier.getOriginalFilename(), contenu, simulation);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException("Lecture du fichier DOME impossible.", e);
        }
    }

    /** Modèle de fichier (CSV « ; », UTF-8 avec BOM pour Excel). */
    public byte[] modeleCsv() {
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] texte = MODELE_CSV.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] contenu = new byte[bom.length + texte.length];
        System.arraycopy(bom, 0, contenu, 0, bom.length);
        System.arraycopy(texte, 0, contenu, bom.length, texte.length);
        return contenu;
    }
}
