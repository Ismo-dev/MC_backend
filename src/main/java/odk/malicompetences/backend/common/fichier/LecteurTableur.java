package odk.malicompetences.backend.common.fichier;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lecture d'un tableau importé : CSV (séparateur « ; » ou « , », UTF-8, BOM d'Excel toléré) ou Excel (.xlsx, première
 * feuille). Renvoie les rangées telles quelles (la rangée 0 porte les en-têtes ; les numéros de ligne du tableur sont
 * conservés). Utilisé par l'import des cohortes et par l'import du référentiel DOME.
 */
public final class LecteurTableur {

    private LecteurTableur() {
    }

    public static List<List<String>> lire(String nomFichier, InputStream contenu) {
        String nom = nomFichier == null ? "" : nomFichier.toLowerCase(Locale.ROOT);
        try {
            if (nom.endsWith(".xlsx") || nom.endsWith(".xls")) {
                return lireExcel(contenu);
            }
            if (nom.endsWith(".csv") || nom.endsWith(".txt")) {
                return lireCsv(new String(contenu.readAllBytes(), StandardCharsets.UTF_8));
            }
            throw new IllegalArgumentException("Format de fichier non pris en charge : utilisez un fichier .csv ou .xlsx.");
        } catch (IOException e) {
            throw new IllegalArgumentException("Fichier illisible : " + e.getMessage());
        }
    }

    /** Position de chaque colonne, par en-tête normalisé ({@link #cle(String)}). */
    public static Map<String, Integer> colonnes(List<String> entetes) {
        Map<String, Integer> colonnes = new HashMap<>();
        for (int i = 0; i < entetes.size(); i++) {
            colonnes.putIfAbsent(cle(entetes.get(i)), i);
        }
        return colonnes;
    }

    /** Valeur d'une cellule (vide si la colonne est absente). */
    public static String valeur(List<String> rang, Map<String, Integer> colonnes, String colonne) {
        Integer i = colonnes.get(colonne);
        return i == null || i >= rang.size() ? "" : rang.get(i).trim();
    }

    public static List<List<String>> lireExcel(InputStream contenu) throws IOException {
        List<List<String>> tableau = new ArrayList<>();
        DataFormatter format = new DataFormatter(Locale.FRANCE);
        try (Workbook classeur = WorkbookFactory.create(contenu)) {
            Sheet feuille = classeur.getSheetAt(0);
            for (Row rang : feuille) {
                List<String> cellules = new ArrayList<>();
                for (int i = 0; i < Math.max(rang.getLastCellNum(), 0); i++) {
                    Cell cellule = rang.getCell(i);
                    cellules.add(cellule == null ? "" : format.formatCellValue(cellule).trim());
                }
                while (tableau.size() < rang.getRowNum()) {
                    tableau.add(List.of());   // conserve la numérotation des lignes du tableur
                }
                tableau.add(cellules);
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Fichier Excel illisible.");
        }
        return tableau;
    }

    public static List<List<String>> lireCsv(String texte) {
        if (texte.startsWith("﻿")) {
            texte = texte.substring(1);   // BOM d'Excel
        }
        String[] lignes = texte.split("\\r?\\n", -1);
        char separateur = lignes.length > 0 && lignes[0].chars().filter(c -> c == ';').count()
                >= lignes[0].chars().filter(c -> c == ',').count() ? ';' : ',';
        List<List<String>> tableau = new ArrayList<>();
        for (String ligne : lignes) {
            tableau.add(decouper(ligne, separateur));
        }
        return tableau;
    }

    /** Découpe une ligne CSV (champs éventuellement entre guillemets, "" = guillemet). */
    public static List<String> decouper(String ligne, char separateur) {
        List<String> champs = new ArrayList<>();
        StringBuilder courant = new StringBuilder();
        boolean entreGuillemets = false;
        for (int i = 0; i < ligne.length(); i++) {
            char c = ligne.charAt(i);
            if (entreGuillemets) {
                if (c == '"' && i + 1 < ligne.length() && ligne.charAt(i + 1) == '"') {
                    courant.append('"');
                    i++;
                } else if (c == '"') {
                    entreGuillemets = false;
                } else {
                    courant.append(c);
                }
            } else if (c == '"') {
                entreGuillemets = true;
            } else if (c == separateur) {
                champs.add(courant.toString().trim());
                courant.setLength(0);
            } else {
                courant.append(c);
            }
        }
        champs.add(courant.toString().trim());
        return champs;
    }

    /** « Téléphone » → « telephone » ; « Prénom » → « prenom ». */
    public static String cle(String entete) {
        String sansAccent = Normalizer.normalize(entete == null ? "" : entete, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sansAccent.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }
}
