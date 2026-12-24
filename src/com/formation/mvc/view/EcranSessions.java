package com.formation.mvc.view;

import com.formation.mvc.controller.FormationController;
import com.formation.mvc.controller.InscriptionController;
import com.formation.mvc.controller.PersonneController;
import com.formation.mvc.controller.SessionController;
import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.metier.Session;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Toutes les sessions, en cartes, avec filtre et recherche. */
class EcranSessions extends VBox {
    // gardés quand l'écran est reconstruit
    private static String recherche = "";
    private static String filtre = "Actives";

    private final MainGUI application;
    private final FlowPane cartes = new FlowPane(18, 18);

    EcranSessions(MainGUI application) {
        super(20);
        this.application = application;
        int nombre = new SessionController().lister().size();
        TextField champ = champRecherche("Formation, code, formateur", recherche, texte -> {
            recherche = texte;
            remplir();
        });
        HBox segments = Ui.style(new HBox(2), "segments");
        ToggleGroup groupe = new ToggleGroup();
        for (String nom : List.of("Actives", "Terminées", "Annulées", "Toutes")) {
            ToggleButton bouton = new ToggleButton(nom);
            bouton.setToggleGroup(groupe);
            bouton.setSelected(nom.equals(filtre));
            bouton.setOnAction(e -> {
                bouton.setSelected(true); // un filtre reste toujours choisi
                filtre = nom;
                remplir();
            });
            segments.getChildren().add(bouton);
        }
        getChildren().addAll(
                Ui.ligne(12, Ui.titre("Sessions", Ui.pluriel(nombre, "session")),
                        Ui.bouton("Exporter en CSV", "download", () -> application.ecrireFichier("inscriptions.csv", "csv", new InscriptionController()::exporter)),
                        Ui.bouton("Nouvelle session", "plus", () -> creer(application), "principal")),
                Ui.ligne(14, segments, Ui.ressort(), champ), cartes);
        // les cartes se partagent toute la largeur
        cartes.widthProperty().addListener((o, avant, largeur) -> repartir());
        remplir();
    }

    private void repartir() {
        double largeur = cartes.getWidth();
        if (largeur > 0) {
            int colonnes = (int) Math.max(1, Math.floor((largeur + 18) / 310));
            cartes.getChildren().forEach(c -> ((VBox) c).setPrefWidth(Math.floor((largeur + 18) / colonnes) - 18));
        }
    }

    static TextField champRecherche(String invite, String valeur, java.util.function.Consumer<String> action) {
        TextField champ = Ui.style(new TextField(valeur), "recherche");
        champ.setPromptText(invite);
        champ.setPrefWidth(290);
        champ.textProperty().addListener((o, avant, apres) -> action.accept(apres));
        return champ;
    }

    /** Compare sans tenir compte des accents ni des majuscules. */
    static boolean contient(String texte, String recherche) {
        return simple(texte).contains(simple(recherche.trim()));
    }

    private static String simple(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    private void remplir() {
        Predicate<Session> garde = s -> {
            boolean close = s.getEtat() == Etat.TERMINEE || s.getEtat() == Etat.ANNULEE;
            switch (filtre) {
                case "Actives": return !close;
                case "Terminées": return s.getEtat() == Etat.TERMINEE;
                case "Annulées": return s.getEtat() == Etat.ANNULEE;
                default: return true;
            }
        };
        cartes.getChildren().clear();
        for (Session s : new SessionController().lister()) {
            String formateur = s.getFormateur() == null ? "" : s.getFormateur().getNom();
            if (garde.test(s) && contient(s.getCodeSession() + " " + s.getFormation().getTitre() + " " + formateur, recherche)) {
                cartes.getChildren().add(carte(s));
            }
        }
        if (cartes.getChildren().isEmpty()) {
            VBox vide = Ui.bloc(Ui.vide("calendar-days", recherche.isBlank() ? "Aucune session ici." : "Aucune session ne correspond à votre recherche."));
            cartes.getChildren().add(vide);
        }
        repartir();
    }

    private VBox carte(Session s) {
        int attente = s.getListeAttente().size();
        VBox carte = Ui.style(new VBox(12,
                Ui.ligne(8, Etats.pastille(s.getEtat()), Ui.ressort(), Ui.court(s.getCodeSession(), "doux", "petit")),
                Ui.texte(s.getFormation().getTitre(), "titre-carte"),
                new VBox(2, Ui.texte(Dates.periode(s), "doux"), Ui.texte(s.getFormateur() == null ? "Sans formateur" : s.getFormateur().getNom(), "doux")),
                Ui.jauge(s.getTauxRemplissage() / 100),
                Ui.ligne(8, Ui.extensible(Ui.texte(s.getInscrits().size() + " inscrits sur " + s.getPlacesMax(), "demi")), Ui.court(attente > 0 ? attente + " en attente" : "", "petit", "ambre-texte"))), "bloc", "carte");
        carte.setFocusTraversable(true);
        carte.setOnMouseClicked(e -> application.ouvrirSession(s));
        carte.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER) {
                application.ouvrirSession(s);
            }
        });
        return carte;
    }

    static void creer(MainGUI application) {
        List<Formation> formations = new FormationController().lister();
        if (formations.isEmpty()) {
            application.dire("Créez d'abord une formation.", true);
            return;
        }
        Formulaire f = new Formulaire(application, "Nouvelle session");
        ComboBox<Formation> formation = f.choix("Formation", formations, formations.get(0), "Choisir", Formation::getTitre);
        TextField code = f.texte("Code de la session", "");
        TextField places = f.texte("Places", "10");
        f.coteACote();
        DatePicker debut = f.date("Premier jour", null);
        DatePicker fin = f.date("Dernier jour", null);
        f.coteACote();
        ComboBox<Formateur> formateur = choixFormateur(f, null);
        f.valider("Créer la session", false, "Session créée.", () -> new SessionController().creer(code.getText(),
                formation.getValue().getCode(), places.getText(), debut.getValue(), fin.getValue(), formateur.getValue()));
        application.panneau(f);
    }

    static ComboBox<Formateur> choixFormateur(Formulaire f, Formateur actuel) {
        List<Formateur> formateurs = new ArrayList<>();
        formateurs.add(null); // pour pouvoir retirer le formateur
        formateurs.addAll(new PersonneController().formateurs());
        return f.choix("Formateur", formateurs, actuel, "À définir", t -> t.getNom() + ", " + t.getSpecialite());
    }
}
