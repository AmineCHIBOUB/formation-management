package com.formation.mvc.view;

import com.formation.mvc.controller.PersonneController;
import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Formateur;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Les apprenants, ou les formateurs. */
class EcranPersonnes extends VBox {
    // une recherche par liste, gardée quand l'écran est reconstruit
    private static String rechercheApprenants = "";
    private static String rechercheFormateurs = "";

    private final PersonneController personnes = new PersonneController();
    private final MainGUI application;
    private final boolean apprenants;
    private final VBox bloc = Ui.bloc();
    private String recherche;

    EcranPersonnes(MainGUI application, boolean apprenants) {
        super(20);
        this.application = application;
        this.apprenants = apprenants;
        this.recherche = apprenants ? rechercheApprenants : rechercheFormateurs;
        TextField champ = EcranSessions.champRecherche(apprenants ? "Nom ou entreprise" : "Nom ou spécialité", recherche, texte -> {
            recherche = texte;
            if (apprenants) {
                rechercheApprenants = texte;
            } else {
                rechercheFormateurs = texte;
            }
            remplir();
        });
        int nombre = apprenants ? personnes.apprenants().size() : personnes.formateurs().size();
        getChildren().addAll(Ui.ligne(12, Ui.titre(apprenants ? "Apprenants" : "Formateurs", Ui.pluriel(nombre, "personne")), champ,
                Ui.bouton(apprenants ? "Nouvel apprenant" : "Nouveau formateur", "plus", this::creer, "principal")), bloc);
        remplir();
    }

    private void remplir() {
        bloc.getChildren().clear();
        if (apprenants) {
            for (Apprenant a : personnes.apprenants()) {
                ligne(a.getNom(), a.getEntreprise(), personnes.sessionsDe(a).size(), () -> personnes.supprimer(a));
            }
        } else {
            for (Formateur f : personnes.formateurs()) {
                ligne(f.getNom(), f.getSpecialite() + ", " + Ui.pluriel(f.getAnneeExperience(), "an") + " d'expérience", personnes.sessionsDe(f).size(), () -> personnes.supprimer(f));
            }
        }
        if (bloc.getChildren().isEmpty()) {
            bloc.getChildren().add(Ui.vide("users", recherche.isBlank() ? "La liste est vide." : "Personne ne correspond à votre recherche."));
        }
    }

    private void ligne(String nom, String detail, int sessions, Runnable supprimer) {
        if (EcranSessions.contient(nom + " " + detail, recherche)) {
            HBox ligne = Ui.style(Ui.ligne(14, Ui.personne(nom, detail), Ui.court(sessions == 0 ? "aucune session" : Ui.pluriel(sessions, "session"), "doux"),
                    Ui.boutonIcone("Supprimer " + nom, "trash-2", () -> application.confirmer("Supprimer " + nom + " de la liste ?", "Supprimer", nom + " est supprimé de la liste.", supprimer))), "rangee-simple");
            bloc.getChildren().add(ligne);
        }
    }

    private void creer() {
        Formulaire f = new Formulaire(application, apprenants ? "Nouvel apprenant" : "Nouveau formateur");
        TextField nom = f.texte("Prénom et nom", "");
        TextField detail = f.texte(apprenants ? "Entreprise" : "Spécialité", "");
        if (apprenants) {
            f.valider("Ajouter", false, "Apprenant ajouté.", () -> personnes.creerApprenant(nom.getText(), detail.getText()));
        } else {
            TextField experience = f.texte("Années d'expérience", "0");
            f.valider("Ajouter", false, "Formateur ajouté.", () -> personnes.creerFormateur(nom.getText(), detail.getText(), experience.getText()));
        }
        application.panneau(f);
    }
}
