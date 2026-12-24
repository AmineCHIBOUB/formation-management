package com.formation.mvc.view;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import javafx.collections.ListChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/** Petits composants communs à tous les écrans. Les couleurs sont dans style.css. */
final class Ui {
    private static final Properties ICONES = new Properties();

    static {
        try (InputStreamReader lecteur = new InputStreamReader(Ui.class.getResourceAsStream("ressources/icones.properties"), StandardCharsets.UTF_8)) {
            ICONES.load(lecteur);
        } catch (IOException e) {
            throw new IllegalStateException("Icônes introuvables", e);
        }
    }

    private Ui() {
    }

    static Node icone(String nom) {
        SVGPath trace = new SVGPath();
        trace.setContent(ICONES.getProperty(nom));
        trace.getStyleClass().add("icone");
        trace.setScaleX(0.8);
        trace.setScaleY(0.8);
        // toutes les icônes occupent le même carré, quelle que soit leur forme
        Pane cadre = new Pane(trace);
        cadre.setMinSize(20, 20);
        cadre.setMaxSize(20, 20);
        trace.setLayoutX(-2);
        trace.setLayoutY(-2);
        // agrandir depuis le centre du dessin d'origine (24 x 24), pas depuis celui du tracé
        trace.setTranslateX((12 - trace.getBoundsInLocal().getCenterX()) * 0.2);
        trace.setTranslateY((12 - trace.getBoundsInLocal().getCenterY()) * 0.2);
        return cadre;
    }

    static <T extends Node> T style(T noeud, String... classes) {
        noeud.getStyleClass().addAll(classes);
        return noeud;
    }

    static Label texte(String contenu, String... classes) {
        Label label = style(new Label(contenu), classes);
        label.setWrapText(true);
        return label;
    }

    /** Label d'une seule ligne, jamais réduit à des points de suspension. */
    static Label court(String contenu, String... classes) {
        Label label = style(new Label(contenu), classes);
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }

    static Button bouton(String texte, String icone, Runnable action, String... classes) {
        Button bouton = style(new Button(texte), classes);
        if (icone != null) {
            bouton.setGraphic(icone(icone));
        }
        bouton.setMinWidth(Region.USE_PREF_SIZE);
        bouton.setOnAction(e -> action.run());
        return bouton;
    }

    static Button boutonIcone(String nom, String icone, Runnable action) {
        Button bouton = bouton("", icone, action, "discret");
        bouton.setAccessibleText(nom);
        bouton.setTooltip(new Tooltip(nom));
        return bouton;
    }

    static HBox ligne(double espace, Node... noeuds) {
        HBox ligne = new HBox(espace, noeuds);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    static Region ressort() {
        Region ressort = new Region();
        HBox.setHgrow(ressort, Priority.ALWAYS);
        return ressort;
    }

    static VBox bloc(Node... noeuds) {
        VBox bloc = style(new VBox(14), "bloc");
        marquerDernier(bloc);
        bloc.getChildren().addAll(noeuds);
        return bloc;
    }

    /** Garde la classe « dernier » sur le dernier enfant, pour lui ôter son trait de séparation. */
    static void marquerDernier(Pane parent) {
        parent.getChildren().addListener((ListChangeListener<Node>) c -> {
            int fin = parent.getChildren().size() - 1;
            for (int i = 0; i <= fin; i++) {
                parent.getChildren().get(i).getStyleClass().remove("dernier");
            }
            if (fin >= 0) {
                parent.getChildren().get(fin).getStyleClass().add("dernier");
            }
        });
    }

    static <T extends Region> T extensible(T region) {
        if (region instanceof VBox) {
            ((VBox) region).setAlignment(Pos.CENTER_LEFT);
        }
        HBox.setHgrow(region, Priority.ALWAYS);
        region.setMaxWidth(Double.MAX_VALUE);
        return region;
    }

    static Node avatar(String nom) {
        String[] mots = nom.trim().split("\\s+");
        String initiales = mots[0].substring(0, 1) + (mots.length > 1 ? mots[mots.length - 1].substring(0, 1) : "");
        Label lettres = new Label(initiales.toUpperCase());
        StackPane rond = style(new StackPane(lettres), "avatar", "teinte" + Math.floorMod(nom.hashCode(), 5));
        rond.setMinSize(36, 36);
        rond.setMaxSize(36, 36);
        return rond;
    }

    /** Nom et détail, avec les initiales. Prend la place disponible. */
    static HBox personne(String nom, String detail) {
        VBox textes = extensible(new VBox(texte(nom, "fort"), texte(detail, "doux")));
        return extensible(ligne(12, avatar(nom), textes));
    }

    static Region jauge(double taux) {
        Region plein = style(new Region(), "jauge-pleine");
        Pane jauge = style(new Pane(plein), "jauge");
        plein.prefWidthProperty().bind(jauge.widthProperty().multiply(Math.max(0, Math.min(1, taux))));
        plein.prefHeightProperty().bind(jauge.heightProperty());
        jauge.setMinHeight(7);
        jauge.setMaxHeight(7);
        return jauge;
    }

    static VBox vide(String icone, String message, Node... actions) {
        VBox vide = style(new VBox(12, icone(icone), texte(message, "doux")), "vide");
        vide.getChildren().addAll(actions);
        return vide;
    }

    static VBox titre(String titre, String detail) {
        return extensible(new VBox(4, texte(titre, "titre"), texte(detail, "doux")));
    }

    static String pluriel(int nombre, String mot) {
        return nombre + " " + mot + (nombre > 1 ? "s" : "");
    }
}
