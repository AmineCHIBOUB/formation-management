package com.formation.mvc.view;

import com.formation.mvc.controller.FormationController;
import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.service.JournalActivite;
import com.formation.mvc.model.service.StatistiquesService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

class EcranTableau extends VBox {
    private final MainGUI application;

    EcranTableau(MainGUI application) {
        super(20);
        this.application = application;
        StatistiquesService stats = new StatistiquesService();
        LocalDate aujourdhui = LocalDate.now();
        getChildren().add(Ui.ligne(12, Ui.titre("Tableau de bord", Dates.complete(aujourdhui)), Ui.bouton("Nouvelle session", "plus", () -> EcranSessions.creer(application), "principal")));

        if (new FormationController().lister().isEmpty()) {
            getChildren().add(Ui.bloc(Ui.vide("sparkles", "Commencez par créer une formation, ou découvrez l'application avec un organisme fictif.",
                    Ui.bouton("Charger des données d'exemple", null, application::chargerExemple, "principal"))));
            return;
        }

        HBox chiffres = Ui.style(new HBox(), "chiffres");
        Ui.marquerDernier(chiffres);
        chiffre(chiffres, "Sessions actives", String.valueOf(stats.actives().size()), "ni terminées, ni annulées");
        chiffre(chiffres, "Inscrits", String.valueOf(stats.inscrits()), "dans les sessions actives");
        chiffre(chiffres, "Remplissage", Math.round(stats.tauxRemplissage()) + " %", "des places proposées");
        chiffre(chiffres, "Liste d'attente", String.valueOf(stats.enAttente()), stats.enAttente() > 0 ? "à placer sur une autre session" : "personne n'attend");

        GridPane grille = new GridPane();
        grille.setHgap(20);
        grille.setVgap(20);
        for (double part : new double[] {58, 42}) {
            ColumnConstraints colonne = new ColumnConstraints();
            colonne.setPercentWidth(part);
            grille.getColumnConstraints().add(colonne);
        }
        grille.addRow(0, prochaines(stats.prochaines(aujourdhui, 5)), alertes(stats.alertes(aujourdhui)));
        grille.addRow(1, demande(stats.inscritsParFormation(5)), activite());
        getChildren().addAll(chiffres, grille);
    }

    private static void chiffre(HBox ligne, String nom, String valeur, String detail) {
        VBox chiffre = Ui.style(new VBox(3, Ui.texte(nom, "doux", "demi"), Ui.court(valeur, "valeur"), Ui.texte(detail, "doux", "petit")), "chiffre");
        chiffre.setPrefWidth(200);
        ligne.getChildren().add(Ui.extensible(chiffre));
    }

    private Node prochaines(List<Session> sessions) {
        VBox bloc = Ui.bloc(Ui.texte("Sessions en cours et à venir", "sous-titre"));
        if (sessions.isEmpty()) {
            bloc.getChildren().add(Ui.vide("calendar-days", "Aucune session datée."));
        }
        for (Session s : sessions) {
            VBox jour = Ui.style(new VBox(Ui.court(String.valueOf(s.getDebut().getDayOfMonth()), "jour"), Ui.court(Dates.mois(s.getDebut()), "petit")), "date");
            jour.setMinWidth(54);
            VBox textes = Ui.extensible(new VBox(2, Ui.texte(s.getFormation().getTitre(), "fort"), Ui.texte(s.getFormateur() == null ? "Sans formateur" : s.getFormateur().getNom(), "doux")));
            HBox places = Ui.ligne(0, Ui.court(s.getInscrits().size() + " sur " + s.getPlacesMax(), "demi"));
            bloc.getChildren().add(cliquable(Ui.ligne(16, jour, textes, places, Etats.pastille(s.getEtat())), s));
        }
        return bloc;
    }

    private Node alertes(List<StatistiquesService.Alerte> alertes) {
        VBox bloc = Ui.bloc(Ui.texte("À traiter", "sous-titre"));
        if (alertes.isEmpty()) {
            bloc.getChildren().add(Ui.vide("circle-check", "Rien ne demande votre attention."));
        }
        for (StatistiquesService.Alerte a : alertes) {
            VBox textes = Ui.extensible(new VBox(2, Ui.texte(a.session.getFormation().getTitre(), "fort"), Ui.texte(a.session.getCodeSession(), "doux")));
            bloc.getChildren().add(cliquable(Ui.ligne(12, textes, Ui.court(a.raison, "pastille", "ambre")), a.session));
        }
        return bloc;
    }

    private HBox cliquable(HBox ligne, Session session) {
        Ui.style(ligne, "rangee");
        ligne.setFocusTraversable(true);
        ligne.setOnMouseClicked(e -> application.ouvrirSession(session));
        ligne.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER) {
                application.ouvrirSession(session);
            }
        });
        return ligne;
    }

    private Node demande(Map<Formation, Integer> inscrits) {
        VBox bloc = Ui.bloc(Ui.texte("Formations les plus suivies", "sous-titre"));
        if (inscrits.isEmpty()) {
            bloc.getChildren().add(Ui.vide("users", "Aucun inscrit pour le moment."));
            return bloc;
        }
        double premier = inscrits.values().iterator().next();
        inscrits.forEach((formation, nombre) -> bloc.getChildren().add(new VBox(6, Ui.ligne(10, Ui.extensible(Ui.texte(formation.getTitre())), Ui.court(String.valueOf(nombre), "fort")), Ui.jauge(nombre / premier))));
        return bloc;
    }

    private Node activite() {
        VBox bloc = Ui.bloc(Ui.ligne(10, Ui.extensible(Ui.texte("Activité récente", "sous-titre")), Ui.bouton("Tout voir", null, () -> application.ouvrir("Activité"), "discret")));
        List<String> evenements = JournalActivite.getInstance().getDerniersEvenements(5);
        if (evenements.isEmpty()) {
            bloc.getChildren().add(Ui.vide("history", "Aucune activité."));
        }
        evenements.forEach(e -> bloc.getChildren().add(EcranActivite.evenement(e)));
        return bloc;
    }
}
