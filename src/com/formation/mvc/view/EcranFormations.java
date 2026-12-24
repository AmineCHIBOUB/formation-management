package com.formation.mvc.view;

import com.formation.mvc.controller.FormationController;
import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.repository.SessionRepository;
import java.util.List;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

class EcranFormations extends VBox {
    private static String recherche = "";

    private final FormationController formations = new FormationController();
    private final MainGUI application;
    private final VBox bloc = Ui.bloc();

    EcranFormations(MainGUI application) {
        super(20);
        this.application = application;
        TextField champ = EcranSessions.champRecherche("Titre, code, programme", recherche, texte -> {
            recherche = texte;
            remplir();
        });
        getChildren().addAll(Ui.ligne(12, Ui.titre("Formations", Ui.pluriel(formations.lister().size(), "formation") + " au catalogue"), champ, Ui.bouton("Nouvelle formation", "plus", this::creer, "principal")), bloc);
        remplir();
    }

    private void remplir() {
        bloc.getChildren().clear();
        for (Formation f : formations.lister()) {
            if (!EcranSessions.contient(f.getCode() + " " + f.getTitre() + " " + String.join(" ", f.getOptions()), recherche)) {
                continue;
            }
            FlowPane programme = new FlowPane(6, 6);
            f.getOptions().forEach(o -> programme.getChildren().add(Ui.court(o, "pastille", "gris")));
            int nombre = SessionRepository.getInstance().trouverParFormation(f).size();
            VBox textes = Ui.extensible(new VBox(8, new VBox(2, Ui.texte(f.getTitre(), "fort"), Ui.texte(f.getCode() + ", " + f.getDureeHeures() + " heures, " + Ui.pluriel(nombre, "session"), "doux")), programme));
            HBox ligne = Ui.style(Ui.ligne(6, textes, Ui.boutonIcone("Modifier " + f.getTitre(), "pencil", () -> modifier(f)),
                    Ui.boutonIcone("Supprimer " + f.getTitre(), "trash-2", () -> application.confirmer("Supprimer la formation « " + f.getTitre() + " » du catalogue ?", "Supprimer", "Formation supprimée.", () -> formations.supprimer(f)))), "rangee-simple");
            bloc.getChildren().add(ligne);
        }
        if (bloc.getChildren().isEmpty()) {
            bloc.getChildren().add(Ui.vide("book-open", recherche.isBlank() ? "Le catalogue est vide." : "Aucune formation ne correspond à votre recherche."));
        }
    }

    private void creer() {
        Formulaire f = new Formulaire(application, "Nouvelle formation");
        List<String> types = formations.types();
        TextField titre = f.texte("Titre", "");
        TextField code = f.texte("Code", "");
        TextField duree = f.texte("Durée en heures", "14");
        f.coteACote();
        ComboBox<String> type = f.choix("Type, pour préremplir le programme", types, types.get(types.size() - 1), "Choisir", t -> t);
        f.valider("Créer la formation", false, "Formation créée.", () -> formations.creer(type.getValue(), code.getText(), titre.getText(), duree.getText()));
        application.panneau(f);
    }

    private void modifier(Formation formation) {
        Formulaire f = new Formulaire(application, "Modifier " + formation.getCode());
        TextField titre = f.texte("Titre", formation.getTitre());
        TextField duree = f.texte("Durée en heures", String.valueOf(formation.getDureeHeures()));
        TextArea programme = f.zone("Programme, un point par ligne", String.join("\n", formation.getOptions()));
        f.valider("Enregistrer", false, "Formation modifiée.", () -> formations.modifier(formation, titre.getText(), duree.getText(), programme.getText()));
        application.panneau(f);
    }
}
