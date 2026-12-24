package com.formation.mvc.view;

import com.formation.mvc.model.metier.Etat;
import javafx.scene.control.Label;

/** Couleur et verbe de chaque état. */
final class Etats {
    private Etats() {
    }

    static Label pastille(Etat etat) {
        return Ui.court(etat.getNom(), "pastille", couleur(etat));
    }

    private static String couleur(Etat etat) {
        switch (etat) {
            case OUVERTE: return "vert";
            case EN_COURS: return "bleu";
            case PLEINE: case FERMEE: return "ambre";
            case ANNULEE: return "rouge";
            default: return "gris";
        }
    }

    static String verbe(Etat etat) {
        switch (etat) {
            case PLANIFIEE: return "Remettre en projet";
            case OUVERTE: return "Ouvrir les inscriptions";
            case FERMEE: return "Fermer les inscriptions";
            case EN_COURS: return "Démarrer";
            case TERMINEE: return "Terminer";
            default: return "Annuler la session";
        }
    }
}
