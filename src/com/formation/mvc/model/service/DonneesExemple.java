package com.formation.mvc.model.service;

import com.formation.mvc.controller.FormationController;
import com.formation.mvc.controller.InscriptionController;
import com.formation.mvc.controller.PersonneController;
import com.formation.mvc.controller.SessionController;
import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Session;
import java.time.LocalDate;
import java.util.List;

/** Organisme de formation entièrement fictif, pour découvrir l'application. Les dates suivent le jour d'installation. */
public class DonneesExemple {
    private static final String[][] APPRENANTS = {{"Camille Roux", "Atelier Nord"}, {"Hugo Lambert", "Atelier Nord"}, {"Inès Fabre", "Volta Énergie"}, {"Louis Garnier", "Volta Énergie"},
        {"Sarah Perrin", "Maison Delmas"}, {"Tom Vidal", "Maison Delmas"}, {"Nora Collin", "Coopérative des Quais"}, {"Paul Mercier", "Coopérative des Quais"}, {"Awa Diop", "Studio Pixel"},
        {"Yanis Benali", "Studio Pixel"}, {"Julie Marchand", "Atelier Nord"}, {"Karim Haddad", "Volta Énergie"}, {"Léa Fontaine", "Studio Pixel"}, {"Marc Weber", "Maison Delmas"}};

    public void remplir() {
        FormationController formations = new FormationController();
        SessionController sessions = new SessionController();
        PersonneController personnes = new PersonneController();
        InscriptionController inscriptions = new InscriptionController();

        formations.creer("Java", "JAVA-01", "Java : les fondamentaux", "35");
        formations.creer("Java", "JAVA-02", "Spring Boot en pratique", "21");
        formations.creer("Web", "WEB-01", "Créer une interface avec React", "28");
        formations.creer("Data", "DATA-01", "SQL et analyse de données", "21");
        formations.creer("Autre", "GEST-01", "Conduire un projet agile", "14");

        Formateur claire = personnes.creerFormateur("Claire Aubry", "Java", "12");
        Formateur david = personnes.creerFormateur("David Morel", "Web", "8");
        Formateur sonia = personnes.creerFormateur("Sonia Lopes", "Data", "15");
        for (String[] a : APPRENANTS) {
            personnes.creerApprenant(a[0], a[1]);
        }

        LocalDate lundi = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - 1L);
        Session java = sessions.creer("JAVA-A", "JAVA-01", "10", lundi.minusWeeks(5), lundi.minusWeeks(5).plusDays(4), claire);
        Session web = sessions.creer("WEB-A", "WEB-01", "6", lundi, lundi.plusDays(3), david);
        Session spring = sessions.creer("JAVA-B", "JAVA-02", "4", lundi.plusWeeks(2), lundi.plusWeeks(2).plusDays(2), claire);
        Session data = sessions.creer("DATA-A", "DATA-01", "8", lundi.plusWeeks(3), lundi.plusWeeks(3).plusDays(2), sonia);
        Session agile = sessions.creer("GEST-A", "GEST-01", "12", lundi.plusWeeks(1), lundi.plusWeeks(1).plusDays(1), null);
        Session data2 = sessions.creer("DATA-B", "DATA-01", "8", lundi.plusWeeks(9), lundi.plusWeeks(9).plusDays(2), sonia);

        inscrire(inscriptions, java, 0, 1, 2, 3, 4, 5, 6);
        inscrire(inscriptions, web, 8, 9, 12, 4, 10);
        inscrire(inscriptions, spring, 0, 1, 2, 3, 5, 11, 13); // quatre places : trois personnes attendent
        inscrire(inscriptions, data, 6, 7, 11, 13, 5);
        inscrire(inscriptions, agile, 10, 7);
        sessions.changerEtat(java, Etat.EN_COURS);
        sessions.changerEtat(java, Etat.TERMINEE);
        sessions.changerEtat(web, Etat.EN_COURS);
        sessions.changerEtat(data2, Etat.PLANIFIEE);
    }

    private void inscrire(InscriptionController inscriptions, Session session, int... numeros) {
        for (int n : numeros) {
            inscriptions.inscrire(session, new PersonneController().trouverApprenant(APPRENANTS[n][0], APPRENANTS[n][1]));
        }
    }
}
