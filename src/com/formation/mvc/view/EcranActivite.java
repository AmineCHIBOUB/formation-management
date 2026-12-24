package com.formation.mvc.view;

import com.formation.mvc.model.service.JournalActivite;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.layout.VBox;

/** Historique alimenté par le pattern Observer. */
class EcranActivite extends VBox {
    EcranActivite() {
        super(20);
        List<String> evenements = JournalActivite.getInstance().getDerniersEvenements(200);
        VBox bloc = Ui.bloc();
        evenements.forEach(e -> bloc.getChildren().add(evenement(e)));
        if (evenements.isEmpty()) {
            bloc.getChildren().add(Ui.vide("history", "Les inscriptions et les changements d'état apparaîtront ici."));
        }
        getChildren().addAll(Ui.titre("Activité", "Les 200 derniers événements des sessions"), bloc);
    }

    /** « date  Session X : message » */
    static Node evenement(String texte) {
        String[] morceaux = texte.split("  ", 2);
        return Ui.ligne(14, Ui.court(morceaux[0], "doux", "petit"), Ui.extensible(Ui.texte(morceaux.length > 1 ? morceaux[1].replaceAll(" : (\\S.*) -> (.*)", " : passe de « $1 » à « $2 »") : "")));
    }
}
