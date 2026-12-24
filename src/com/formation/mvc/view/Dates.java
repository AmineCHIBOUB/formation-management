package com.formation.mvc.view;

import com.formation.mvc.model.metier.Session;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Dates {
    private Dates() {
    }

    private static String format(LocalDate date, String modele) {
        return date.format(DateTimeFormatter.ofPattern(modele, Locale.FRENCH));
    }

    static String complete(LocalDate date) {
        String texte = format(date, "EEEE d MMMM yyyy");
        return texte.substring(0, 1).toUpperCase() + texte.substring(1);
    }

    static String mois(LocalDate date) {
        return format(date, "MMM");
    }

    static String periode(Session s) {
        if (s.getDebut() == null) {
            return "Dates à définir";
        }
        return s.getDebut().equals(s.getFin()) ? "Le " + format(s.getDebut(), "d MMMM yyyy") : "Du " + format(s.getDebut(), "d MMM") + " au " + format(s.getFin(), "d MMM yyyy");
    }
}
