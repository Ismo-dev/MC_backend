package odk.malicompetences.backend.competence.service;

import java.util.regex.Pattern;

/**
 * Règles du code DOME (note de présentation du DOME, ANPE, mai 2026, §6) : le code d'un métier / emploi tient sur
 * 8 chiffres ; ses 2 premiers désignent la branche d'activités, ses 4 premiers la famille professionnelle, ses 6
 * premiers la sous-famille. Les compétences opérationnelles (niveau 5, propres à MaliCompétences) prennent le code
 * de leur métier suivi d'un tiret et de 2 chiffres (ex. « 12020105-01 »).
 */
public final class CodeDome {

    private static final Pattern COMPETENCE = Pattern.compile("\\d{8}-\\d{2}");
    private static final Pattern CHIFFRES = Pattern.compile("\\d+");

    private CodeDome() {
    }

    /** Niveau DOME déduit de la forme du code (1 à 5), ou 0 si le code n'a pas une forme reconnue. */
    public static int niveau(String code) {
        if (code == null) return 0;
        if (COMPETENCE.matcher(code).matches()) return 5;
        if (!CHIFFRES.matcher(code).matches()) return 0;
        return switch (code.length()) {
            case 2 -> 1;
            case 4 -> 2;
            case 6 -> 3;
            case 8 -> 4;
            default -> 0;
        };
    }

    /** Code du parent attendu (null pour une branche). */
    public static String codeParent(String code) {
        return switch (niveau(code)) {
            case 2 -> code.substring(0, 2);
            case 3 -> code.substring(0, 4);
            case 4 -> code.substring(0, 6);
            case 5 -> code.substring(0, 8);
            default -> null;
        };
    }

    /**
     * Vérifie qu'un code convient à un nœud de ce niveau placé sous ce parent ; un code vide est admis (nœud
     * provisoire). Un nœud codé exige un parent codé dont le code préfixe le sien.
     */
    public static void verifier(int niveau, String code, String codeDuParent) {
        if (code == null) return;
        if (niveau(code) != niveau) {
            throw new IllegalArgumentException("Code DOME « " + code + " » invalide pour le niveau " + niveau
                    + " : attendu " + forme(niveau) + ".");
        }
        if (niveau > 1 && (codeDuParent == null || !codeDuParent.equals(codeParent(code)))) {
            throw new IllegalArgumentException("Le code DOME « " + code + " » doit commencer par le code de son parent ("
                    + (codeDuParent == null ? "parent sans code" : codeDuParent) + ").");
        }
    }

    static String forme(int niveau) {
        return switch (niveau) {
            case 1 -> "2 chiffres (branche d'activités)";
            case 2 -> "4 chiffres (famille professionnelle)";
            case 3 -> "6 chiffres (sous-famille professionnelle)";
            case 4 -> "8 chiffres (métier / emploi)";
            case 5 -> "code du métier suivi de « -NN » (compétence opérationnelle)";
            default -> "un niveau de 1 à 5";
        };
    }
}
