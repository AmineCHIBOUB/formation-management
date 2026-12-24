package com.formation.mvc.controller;

/** Vérifications communes aux formulaires. */
final class Saisie {
    private Saisie() {
    }

    static String texte(String valeur, String nom, int longueur) {
        String v = valeur == null ? "" : valeur.trim();
        if (v.isEmpty()) {
            throw new RegleException(nom + " est à remplir.");
        }
        if (v.length() > longueur) {
            throw new RegleException(nom + " : " + longueur + " caractères au maximum.");
        }
        return v;
    }

    static int entier(String valeur, String nom, int minimum, int maximum) {
        int n;
        try {
            n = Integer.parseInt(valeur == null ? "" : valeur.trim());
        } catch (NumberFormatException e) {
            throw new RegleException(nom + " doit être un nombre entier.");
        }
        if (n < minimum || n > maximum) {
            throw new RegleException(nom + " doit être entre " + minimum + " et " + maximum + ".");
        }
        return n;
    }
}
