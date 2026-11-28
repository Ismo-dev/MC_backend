package odk.malicompetences.backend.cohorte.service;

import odk.malicompetences.backend.cohorte.dto.CohorteDtos.LigneCohorte;
import odk.malicompetences.backend.common.fichier.LecteurTableur;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lit un fichier de cohorte CSV (séparateur « ; » ou « , », UTF-8) ou Excel (.xlsx, première feuille).
 * Première ligne = en-têtes : telephone, nom, prenom obligatoires ; email, niveau facultatifs (casse et accents
 * indifférents : « Téléphone », « Prénom » acceptés). Au plus {@value #MAX_LIGNES} personnes par fichier.
 */
@Component
public class LecteurFichierCohorte {

    static final int MAX_LIGNES = 5000;
    private static final List<String> OBLIGATOIRES = List.of("telephone", "nom", "prenom");

    public List<LigneCohorte> lire(String nomFichier, InputStream contenu) {
        return enLignes(LecteurTableur.lire(nomFichier, contenu));
    }

    static List<List<String>> lireCsv(String texte) {
        return LecteurTableur.lireCsv(texte);
    }

    static List<String> decouper(String ligne, char separateur) {
        return LecteurTableur.decouper(ligne, separateur);
    }

    private static List<LigneCohorte> enLignes(List<List<String>> tableau) {
        if (tableau.isEmpty() || tableau.get(0).stream().allMatch(String::isBlank)) {
            throw new IllegalArgumentException("Le fichier est vide : la première ligne doit contenir les en-têtes "
                    + "telephone ; nom ; prenom ; email ; niveau.");
        }
        Map<String, Integer> colonnes = new HashMap<>();
        List<String> entetes = tableau.get(0);
        for (int i = 0; i < entetes.size(); i++) {
            colonnes.putIfAbsent(cle(entetes.get(i)), i);
        }
        List<String> manquantes = OBLIGATOIRES.stream().filter(c -> !colonnes.containsKey(c)).toList();
        if (!manquantes.isEmpty()) {
            throw new IllegalArgumentException("Colonne(s) obligatoire(s) absente(s) : " + String.join(", ", manquantes)
                    + ". En-têtes attendus : telephone ; nom ; prenom ; email ; niveau.");
        }
        List<LigneCohorte> lignes = new ArrayList<>();
        for (int i = 1; i < tableau.size(); i++) {
            List<String> rang = tableau.get(i);
            if (rang.stream().allMatch(String::isBlank)) {
                continue;
            }
            if (lignes.size() >= MAX_LIGNES) {
                throw new IllegalArgumentException("Au plus " + MAX_LIGNES + " personnes par fichier : découpez la cohorte.");
            }
            lignes.add(new LigneCohorte(i + 1, valeur(rang, colonnes, "telephone"), valeur(rang, colonnes, "nom"),
                    valeur(rang, colonnes, "prenom"), valeur(rang, colonnes, "email"), valeur(rang, colonnes, "niveau")));
        }
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("Le fichier ne contient aucune personne.");
        }
        return lignes;
    }

    private static String valeur(List<String> rang, Map<String, Integer> colonnes, String colonne) {
        Integer i = colonnes.get(colonne);
        return i == null || i >= rang.size() ? "" : rang.get(i).trim();
    }

    static String cle(String entete) {
        return LecteurTableur.cle(entete);
    }
}
