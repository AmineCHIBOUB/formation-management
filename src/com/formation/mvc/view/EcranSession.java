package com.formation.mvc.view;

import com.formation.mvc.controller.InscriptionController;
import com.formation.mvc.controller.PersonneController;
import com.formation.mvc.controller.SessionController;
import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.metier.Session.ResultatInscription;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Une session : son cycle de vie, ses inscrits et sa liste d'attente. */
class EcranSession extends VBox {
    private final SessionController sessions = new SessionController();
    private final InscriptionController inscriptions = new InscriptionController();
    private final MainGUI application;
    private final Session session;
    private final boolean close;

    EcranSession(MainGUI application, Session session) {
        super(20);
        this.application = application;
        this.session = session;
        this.close = session.getEtat() == Etat.TERMINEE || session.getEtat() == Etat.ANNULEE;

        HBox actions = Ui.ligne(12, Ui.titre(session.getFormation().getTitre(), session.getCodeSession() + ", " + session.getFormation().getDureeHeures() + " heures"));
        if (!close) {
            actions.getChildren().add(Ui.bouton("Modifier", "pencil", this::modifier));
        }
        if (session.getEtat() != Etat.TERMINEE && session.getEtat() != Etat.EN_COURS) {
            actions.getChildren().add(Ui.boutonIcone("Supprimer la session", "trash-2", () -> application.confirmer("Supprimer la session " + session.getCodeSession() + " et ses inscriptions ?", "Supprimer", "Session supprimée.", () -> {
                sessions.supprimer(session);
                application.ouvrir("Sessions");
            })));
        }

        VBox gauche = new VBox(20, inscrits());
        if (!session.getListeAttente().isEmpty()) {
            gauche.getChildren().add(attente());
        }
        HBox.setHgrow(gauche, Priority.ALWAYS);
        VBox droite = new VBox(20, cycle(), resume());
        droite.setMinWidth(330);
        droite.setMaxWidth(330);
        getChildren().addAll(Ui.bouton("Sessions", "arrow-left", () -> application.ouvrir("Sessions"), "discret", "retour"), actions, new HBox(20, gauche, droite));
    }

    private Node inscrits() {
        List<Apprenant> liste = session.getInscrits();
        HBox tete = Ui.ligne(10, Ui.extensible(Ui.texte("Inscrits", "sous-titre")));
        if (session.getEtat().peutInscrire() || session.getEtat().peutMettreEnAttente()) {
            tete.getChildren().add(Ui.bouton("Inscrire quelqu'un", "user-plus", this::inscrire, "principal"));
        }
        VBox bloc = Ui.bloc(tete);
        if (liste.isEmpty()) {
            bloc.getChildren().add(Ui.vide("users", "Personne n'est inscrit."));
        }
        for (Apprenant a : liste) {
            HBox ligne = Ui.style(Ui.ligne(10, Ui.personne(a.getNom(), a.getEntreprise())), "rangee-simple");
            if (session.getEtat() == Etat.TERMINEE) {
                ligne.getChildren().add(Ui.bouton("Attestation", "file-text", () -> application.ecrireFichier("attestation-" + nomDeFichier(a.getNom()) + ".pdf", "pdf", f -> inscriptions.attestation(session, a, f))));
            } else if (!close) {
                ligne.getChildren().add(Ui.boutonIcone("Désinscrire " + a.getNom(), "user-minus", () -> desinscrire(a)));
            }
            bloc.getChildren().add(ligne);
        }
        return bloc;
    }

    static String nomDeFichier(String nom) {
        return java.text.Normalizer.normalize(nom, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    private Node attente() {
        VBox bloc = Ui.bloc(new VBox(3, Ui.texte("Liste d'attente", "sous-titre"), Ui.texte(close ? "Ces personnes n'ont pas eu de place." : "La première personne est inscrite dès qu'une place se libère.", "doux")));
        int position = 1;
        for (Apprenant a : session.getListeAttente()) {
            HBox ligne = Ui.style(Ui.ligne(12, Ui.court(String.valueOf(position++), "position"), Ui.personne(a.getNom(), a.getEntreprise())), "rangee-simple");
            if (!close) {
                ligne.getChildren().add(Ui.boutonIcone("Retirer " + a.getNom(), "user-minus", () -> desinscrire(a)));
            }
            bloc.getChildren().add(ligne);
        }
        return bloc;
    }

    /** Pattern State : l'état courant dit vers quels états on peut aller. */
    private Node cycle() {
        VBox bloc = Ui.bloc(Ui.ligne(10, Ui.extensible(Ui.texte("État", "sous-titre")), Etats.pastille(session.getEtat())));
        if (close) {
            bloc.getChildren().add(Ui.texte(session.getEtat() == Etat.TERMINEE ? "La session est terminée. Les attestations sont prêtes." : "La session est annulée.", "doux"));
            return bloc;
        }
        // dans l'ordre de la vie d'une session, l'annulation en dernier
        List<Etat> suivants = session.getEtat().getTransitionsPossibles().stream()
                .sorted(Comparator.comparing((Etat e) -> e == Etat.ANNULEE).thenComparing(e -> e == Etat.PLANIFIEE).thenComparing(Comparator.naturalOrder())).collect(Collectors.toList());
        for (Etat suivant : suivants) {
            // PLEINE dépend des places, et rouvrir une session pleine n'aurait pas d'effet
            if (suivant == Etat.PLEINE || (suivant == Etat.OUVERTE && session.getEtat() == Etat.PLEINE)) {
                continue;
            }
            boolean definitif = suivant == Etat.ANNULEE || suivant == Etat.TERMINEE;
            Runnable changer = () -> sessions.changerEtat(session, suivant);
            String message = "Session " + suivant.getNom().toLowerCase() + ".";
            javafx.scene.control.Button bouton = Ui.bouton(Etats.verbe(suivant), null, definitif
                    ? () -> application.confirmer(suivant == Etat.ANNULEE ? "Annuler cette session ? Ce choix est définitif." : "Terminer cette session ? Elle ne pourra plus être modifiée.", Etats.verbe(suivant), message, changer)
                    : () -> application.agir(message, changer), suivant == Etat.ANNULEE ? "danger-leger" : "normal");
            bouton.setMaxWidth(Double.MAX_VALUE);
            bloc.getChildren().add(bouton);
        }
        return bloc;
    }

    private Node resume() {
        VBox bloc = Ui.bloc(Ui.texte("Organisation", "sous-titre"),
                info("Dates", Dates.periode(session)), info("Formateur", session.getFormateur() == null ? "À définir" : session.getFormateur().getNom()),
                new VBox(8, info("Places", session.getInscrits().size() + " prises sur " + session.getPlacesMax()), Ui.jauge(session.getTauxRemplissage() / 100)));
        if (!session.getFormation().getOptions().isEmpty()) {
            bloc.getChildren().add(info("Programme", String.join(", ", session.getFormation().getOptions())));
        }
        return bloc;
    }

    private static VBox info(String nom, String valeur) {
        return new VBox(2, Ui.texte(nom, "doux", "petit"), Ui.texte(valeur, "demi"));
    }

    private void desinscrire(Apprenant a) {
        try {
            List<Apprenant> entres = inscriptions.desinscrire(session, a);
            application.enregistrer(entres.isEmpty() ? a.getNom() + " ne fait plus partie de la session."
                    : a.getNom() + " est désinscrit. " + entres.get(0).getNom() + " prend la place.");
        } catch (com.formation.mvc.controller.RegleException e) {
            application.dire(e.getMessage(), true);
        }
    }

    private void inscrire() {
        List<Apprenant> libres = new PersonneController().apprenants().stream()
                .filter(a -> !session.getInscrits().contains(a) && !session.getListeAttente().contains(a)).collect(Collectors.toList());
        if (libres.isEmpty()) {
            application.dire("Tous les apprenants sont déjà dans cette session. Ajoutez-en dans « Apprenants ».", true);
            return;
        }
        boolean pleine = session.getEtat().peutMettreEnAttente();
        Formulaire f = new Formulaire(application, pleine ? "Ajouter à la liste d'attente" : "Inscrire quelqu'un");
        ComboBox<Apprenant> choix = f.choix("Apprenant", libres, null, "Choisir une personne", a -> a.getNom() + ", " + a.getEntreprise());
        f.valider(pleine ? "Mettre en attente" : "Inscrire", false, null, () -> {
            ResultatInscription resultat = inscriptions.inscrire(session, choix.getValue());
            application.dire(choix.getValue().getNom() + (resultat == ResultatInscription.INSCRIT ? " est inscrit." : " est en liste d'attente, position " + session.getListeAttente().size() + "."), false);
        });
        application.panneau(f);
    }

    private void modifier() {
        Formulaire f = new Formulaire(application, "Modifier la session");
        TextField places = f.texte("Places", String.valueOf(session.getPlacesMax()));
        DatePicker debut = f.date("Premier jour", session.getDebut());
        DatePicker fin = f.date("Dernier jour", session.getFin());
        f.coteACote();
        ComboBox<Formateur> formateur = EcranSessions.choixFormateur(f, session.getFormateur());
        f.valider("Enregistrer", false, "Session modifiée.", () -> sessions.modifier(session, places.getText(), debut.getValue(), fin.getValue(), formateur.getValue()));
        application.panneau(f);
    }
}
