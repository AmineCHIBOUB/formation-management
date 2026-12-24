package com.formation.mvc.view;

import com.formation.mvc.controller.RegleException;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.service.DonneesExemple;
import com.formation.mvc.model.service.PersistanceService;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

/** Fenêtre principale : menu, écran affiché, panneaux et messages. */
public class MainGUI extends Application {
    private final PersistanceService persistance = new PersistanceService();
    private final Map<String, Button> menu = new LinkedHashMap<>();
    private final ScrollPane zone = new ScrollPane();
    private final StackPane racine = new StackPane();
    private final StackPane voile = Ui.style(new StackPane(), "voile");
    private final VBox messages = new VBox();
    private final PauseTransition disparition = new PauseTransition(Duration.seconds(5));
    private Supplier<Node> ecran;
    private boolean demonstration;
    private Stage fenetre;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.FRANCE); // calendriers en français
        fenetre = stage;
        for (String police : new String[] {"Normal", "Demi", "Gras"}) {
            Font.loadFont(getClass().getResourceAsStream("ressources/" + police + ".ttf"), 14);
        }
        demonstration = getParameters().getRaw().contains("--demo");

        zone.setFitToWidth(true);
        voile.setVisible(false);
        voile.setOnMousePressed(e -> {
            if (e.getTarget() == voile) {
                fermerPanneau();
            }
        });
        messages.setPickOnBounds(false);
        messages.setAlignment(Pos.BOTTOM_RIGHT);
        disparition.setOnFinished(e -> messages.getChildren().clear());

        BorderPane cadre = new BorderPane(zone);
        cadre.setLeft(barreLaterale());
        Ui.style(racine, "racine", "clair");
        racine.getChildren().addAll(cadre, voile, messages);

        Scene scene = new Scene(racine, 1280, 820);
        scene.getStylesheets().add(getClass().getResource("ressources/style.css").toExternalForm());
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                fermerPanneau();
            }
        });
        stage.setTitle("Cursus, gestion de formations");
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.setScene(scene);
        charger();
        ouvrir("Tableau de bord");
        stage.show();
    }

    private VBox barreLaterale() {
        Circle point = Ui.style(new Circle(5), "logo-point");
        StackPane logo = Ui.style(new StackPane(point), "logo");
        logo.setMinSize(34, 34);
        logo.setMaxSize(34, 34);
        HBox marque = Ui.style(Ui.ligne(11, logo, Ui.court("Cursus", "marque")), "ligne-marque");

        VBox liens = new VBox(4);
        entree(liens, "Tableau de bord", "layout-dashboard", () -> new EcranTableau(this));
        entree(liens, "Sessions", "calendar-days", () -> new EcranSessions(this));
        entree(liens, "Formations", "book-open", () -> new EcranFormations(this));
        entree(liens, "Apprenants", "users", () -> new EcranPersonnes(this, true));
        entree(liens, "Formateurs", "presentation", () -> new EcranPersonnes(this, false));
        entree(liens, "Activité", "history", () -> new EcranActivite());
        VBox.setVgrow(liens, Priority.ALWAYS);

        Button theme = Ui.bouton("Changer le thème", "moon", () -> {
            boolean sombre = racine.getStyleClass().remove("sombre");
            racine.getStyleClass().removeAll("clair");
            racine.getStyleClass().add(sombre ? "clair" : "sombre");
        }, "lien-menu");
        theme.setMaxWidth(Double.MAX_VALUE);
        VBox barre = Ui.style(new VBox(26, marque, liens, theme), "laterale");
        barre.setMinWidth(236);
        return barre;
    }

    private void entree(VBox liens, String nom, String icone, Supplier<Node> contenu) {
        Button lien = Ui.bouton(nom, icone, () -> afficher(nom, contenu), "lien-menu");
        lien.setMaxWidth(Double.MAX_VALUE);
        menu.put(nom, lien);
        liens.getChildren().add(lien);
    }

    private void afficher(String nom, Supplier<Node> contenu) {
        ecran = contenu;
        menu.forEach((n, lien) -> {
            lien.getStyleClass().remove("actif");
            if (n.equals(nom)) {
                lien.getStyleClass().add("actif");
            }
        });
        rafraichir();
        zone.setVvalue(0);
    }

    void ouvrir(String nom) {
        menu.get(nom).fire();
    }

    void ouvrirSession(Session session) {
        afficher("Sessions", () -> new EcranSession(this, session));
    }

    private void rafraichir() {
        StackPane page = Ui.style(new StackPane(ecran.get()), "page");
        page.setAlignment(Pos.TOP_CENTER);
        zone.setContent(page);
        // le bouton utilisé a pu disparaître : on repart du menu plutôt que d'un bouton au hasard
        menu.values().stream().filter(lien -> lien.getStyleClass().contains("actif")).forEach(Node::requestFocus);
    }

    // ----- panneaux et messages -----

    void panneau(Formulaire formulaire) {
        voile.getChildren().setAll(formulaire);
        voile.setVisible(true);
        // le premier champ, pas la croix
        Platform.runLater(() -> {
            Node champ = formulaire.lookup(".text-field");
            if (champ != null) {
                champ.requestFocus();
            }
        });
    }

    void fermerPanneau() {
        voile.setVisible(false);
        voile.getChildren().clear();
    }

    void confirmer(String question, String bouton, String message, Runnable action) {
        Formulaire formulaire = new Formulaire(this, "Confirmer");
        formulaire.note(question);
        formulaire.valider(bouton, true, message, action);
        panneau(formulaire);
    }

    /** Exécute une action directe et montre son résultat. */
    void agir(String message, Runnable action) {
        try {
            action.run();
            enregistrer(message);
        } catch (RegleException e) {
            dire(e.getMessage(), true);
        }
    }

    void dire(String texte, boolean probleme) {
        HBox message = Ui.style(Ui.ligne(10, Ui.icone(probleme ? "triangle-alert" : "circle-check"), Ui.texte(texte)), "message", probleme ? "probleme" : "reussite");
        message.setMaxWidth(480);
        messages.getChildren().setAll(message);
        Ui.style(messages, "messages");
        disparition.playFromStart();
    }

    // ----- fichiers -----

    /** Chaque changement est enregistré tout de suite : rien n'est perdu si l'application s'arrête. */
    void enregistrer(String message) {
        rafraichir();
        if (message != null) {
            dire(message, false);
        }
        if (demonstration) {
            return;
        }
        try {
            persistance.sauvegarder();
        } catch (IOException e) {
            dire("L'enregistrement a échoué : " + e.getMessage(), true);
        }
    }

    private void charger() {
        if (demonstration) {
            persistance.vider();
            new DonneesExemple().remplir();
            return;
        }
        try {
            Path illisible = persistance.charger();
            if (illisible != null) {
                dire("Le fichier de données est illisible. Il est gardé ici : " + illisible, true);
            }
        } catch (IOException e) {
            dire("Le fichier de données ne peut pas être ouvert : " + e.getMessage(), true);
        }
    }

    void chargerExemple() {
        agir("Données d'exemple ajoutées.", () -> new DonneesExemple().remplir());
    }

    interface Ecriture {
        void ecrire(Path fichier) throws IOException;
    }

    void ecrireFichier(String nom, String type, Ecriture ecriture) {
        FileChooser choix = new FileChooser();
        choix.setInitialFileName(nom);
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter(type.toUpperCase(), "*." + type));
        File fichier = choix.showSaveDialog(fenetre);
        if (fichier == null) {
            return;
        }
        try {
            ecriture.ecrire(fichier.toPath());
            dire("Fichier créé : " + fichier.getName(), false);
        } catch (IOException | RegleException e) {
            dire("Fichier non créé : " + e.getMessage(), true);
        }
    }
}
