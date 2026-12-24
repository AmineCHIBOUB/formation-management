package com.formation.mvc.view;

import com.formation.mvc.controller.RegleException;
import java.util.List;
import java.util.function.Function;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Panneau de saisie. L'action peut lever une RegleException : le message s'affiche et la saisie reste. */
class Formulaire extends VBox {
    private final Label erreur = Ui.texte("", "erreur");
    private final VBox champs = new VBox(16);
    private final MainGUI application;

    Formulaire(MainGUI application, String titre) {
        super(20);
        this.application = application;
        Ui.style(this, "panneau");
        setMaxWidth(500);
        setMaxHeight(USE_PREF_SIZE);
        erreur.setManaged(false);
        erreur.setVisible(false);
        erreur.setMaxWidth(Double.MAX_VALUE);
        getChildren().addAll(Ui.ligne(10, Ui.extensible(Ui.texte(titre, "titre-panneau")), Ui.boutonIcone("Fermer", "x", application::fermerPanneau)), erreur, champs);
    }

    private <T extends Node> T ajouter(String nom, T champ) {
        Label label = Ui.style(new Label(nom), "nom-champ");
        label.setLabelFor(champ);
        champs.getChildren().add(new VBox(6, label, champ));
        return champ;
    }

    void note(String texte) {
        champs.getChildren().add(Ui.texte(texte));
    }

    TextField texte(String nom, String valeur) {
        return ajouter(nom, new TextField(valeur));
    }

    TextArea zone(String nom, String valeur) {
        TextArea zone = new TextArea(valeur);
        zone.setPrefRowCount(4);
        return ajouter(nom, zone);
    }

    DatePicker date(String nom, java.time.LocalDate valeur) {
        DatePicker date = new DatePicker(valeur);
        date.setMaxWidth(Double.MAX_VALUE);
        return ajouter(nom, date);
    }

    <T> ComboBox<T> choix(String nom, List<T> valeurs, T choisi, String vide, Function<T, String> affichage) {
        ComboBox<T> choix = new ComboBox<>(FXCollections.observableArrayList(valeurs));
        choix.setConverter(new StringConverter<>() {
            @Override
            public String toString(T valeur) {
                return valeur == null ? vide : affichage.apply(valeur);
            }

            @Override
            public T fromString(String texte) {
                return null;
            }
        });
        choix.setPromptText(vide);
        choix.setValue(choisi);
        choix.setMaxWidth(Double.MAX_VALUE);
        return ajouter(nom, choix);
    }

    /** Met les deux derniers champs côte à côte. */
    void coteACote() {
        int n = champs.getChildren().size();
        VBox droite = (VBox) champs.getChildren().remove(n - 1);
        VBox gauche = (VBox) champs.getChildren().remove(n - 2);
        HBox ligne = new HBox(14, Ui.extensible(gauche), Ui.extensible(droite));
        gauche.setPrefWidth(200);
        droite.setPrefWidth(200);
        champs.getChildren().add(ligne);
    }

    /** message : confirmation affichée après la réussite, ou null. */
    void valider(String bouton, boolean dangereux, String message, Runnable action) {
        Button annuler = Ui.bouton(dangereux ? "Garder" : "Annuler", null, application::fermerPanneau);
        annuler.setCancelButton(true);
        Button valider = Ui.bouton(bouton, null, () -> {
            try {
                action.run();
            } catch (RegleException e) {
                erreur.setText(e.getMessage());
                erreur.setManaged(true);
                erreur.setVisible(true);
                return;
            }
            application.fermerPanneau();
            application.enregistrer(message);
        }, dangereux ? "danger" : "principal");
        valider.setDefaultButton(true);
        HBox actions = Ui.ligne(10, annuler, valider);
        actions.setAlignment(Pos.CENTER_RIGHT);
        getChildren().add(actions);
    }
}
