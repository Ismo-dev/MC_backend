package odk.malicompetences.backend.cohorte.service;

import odk.malicompetences.backend.cohorte.dto.CohorteDtos.LigneCohorte;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LecteurFichierCohorteTest {

    private final LecteurFichierCohorte lecteur = new LecteurFichierCohorte();

    private List<LigneCohorte> csv(String texte) {
        return lecteur.lire("cohorte.csv", new ByteArrayInputStream(texte.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void csvAvecPointVirguleBomEtEnTetesAccentues() {
        List<LigneCohorte> lignes = csv("﻿Téléphone;Nom;Prénom;Email;Niveau\n+22370000001;Traoré;Aminata;;EXPERT\n\n76000002;Diarra;Seydou;s@x.ml;\n");
        assertEquals(2, lignes.size());
        assertEquals(new LigneCohorte(2, "+22370000001", "Traoré", "Aminata", "", "EXPERT"), lignes.get(0));
        assertEquals(4, lignes.get(1).ligne(), "le numéro de ligne est celui du tableur (ligne vide comprise)");
        assertEquals("s@x.ml", lignes.get(1).email());
    }

    @Test
    void csvAvecVirgulesEtGuillemets() {
        List<LigneCohorte> lignes = csv("telephone,nom,prenom\n70000001,\"Coulibaly, dit \"\"Papa\"\"\",Moussa\n");
        assertEquals("Coulibaly, dit \"Papa\"", lignes.get(0).nom());
        assertEquals("", lignes.get(0).niveau(), "colonne facultative absente");
    }

    @Test
    void lesColonnesObligatoiresSontExigees() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> csv("telephone;nom\n70000001;Keïta\n"));
        assertTrue(e.getMessage().contains("prenom"));
    }

    @Test
    void unFichierSansPersonneEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> csv("telephone;nom;prenom\n\n"));
        assertThrows(IllegalArgumentException.class, () -> csv(""));
    }

    @Test
    void unFormatInconnuEstRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> lecteur.lire("cohorte.pdf", new ByteArrayInputStream(new byte[]{1, 2, 3})));
    }

    @Test
    void fichierExcel() throws IOException {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try (XSSFWorkbook classeur = new XSSFWorkbook()) {
            var feuille = classeur.createSheet("Cohorte");
            var entete = feuille.createRow(0);
            String[] titres = {"Telephone", "Nom", "Prenom", "Niveau"};
            for (int i = 0; i < titres.length; i++) entete.createCell(i).setCellValue(titres[i]);
            var ligne = feuille.createRow(1);
            ligne.createCell(0).setCellValue(70000001);          // numéro saisi comme nombre dans Excel
            ligne.createCell(1).setCellValue("Sangaré");
            ligne.createCell(2).setCellValue("Oumou");
            ligne.createCell(3).setCellValue("Débutant");
            classeur.write(sortie);
        }
        List<LigneCohorte> lignes = lecteur.lire("cohorte.xlsx", new ByteArrayInputStream(sortie.toByteArray()));
        assertEquals(1, lignes.size());
        assertEquals("70000001", lignes.get(0).telephone());
        assertEquals("Débutant", lignes.get(0).niveau());
        assertEquals(2, lignes.get(0).ligne());
    }

    @Test
    void lesNiveauxSaisisLibrementSontReconnus() {
        assertEquals(odk.malicompetences.backend.competence.entity.NiveauCompetence.INTERMEDIAIRE,
                ImportCohorteService.niveau(" intermédiaire "));
        assertThrows(IllegalArgumentException.class, () -> ImportCohorteService.niveau("maître"));
    }
}
