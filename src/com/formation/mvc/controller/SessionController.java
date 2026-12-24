package com.formation.mvc.controller;

import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.repository.FormationRepository;
import com.formation.mvc.model.repository.SessionRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class SessionController {
    private final SessionRepository sessions = SessionRepository.getInstance();
    private final FormationRepository formations = FormationRepository.getInstance();

    /** Par date de début ; les sessions sans date à la fin. */
    public List<Session> lister() {
        return sessions.trouverToutes().stream().sorted(Comparator.comparing(Session::getDebut, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Session::getCodeSession)).collect(Collectors.toList());
    }

    public Session creer(String code, String codeFormation, String places, LocalDate debut, LocalDate fin, Formateur formateur) {
        String c = Saisie.texte(code, "Le code", 20);
        if (sessions.trouverParCode(c) != null) {
            throw new RegleException("Le code " + c + " est déjà utilisé.");
        }
        Formation formation = codeFormation == null ? null : formations.trouverParCode(codeFormation);
        if (formation == null) {
            throw new RegleException("Choisissez une formation.");
        }
        Session session = new Session(c, formation, Saisie.entier(places, "Le nombre de places", 1, 500));
        planifier(session, session.getPlacesMax(), debut, fin, formateur);
        sessions.sauvegarder(session);
        return session;
    }

    public void modifier(Session session, String places, LocalDate debut, LocalDate fin, Formateur formateur) {
        exigerNonClose(session);
        planifier(session, Saisie.entier(places, "Le nombre de places", 1, 500), debut, fin, formateur);
    }

    private void planifier(Session session, int places, LocalDate debut, LocalDate fin, Formateur formateur) {
        // essai sur une copie : si une règle refuse, la vraie session n'a pas bougé
        Session essai = new Session(session.getCodeSession(), session.getFormation(), places);
        try {
            essai.setDates(debut, fin);
        } catch (IllegalArgumentException e) {
            throw new RegleException("Donnez un début et une fin, dans l'ordre, ou laissez les deux vides.");
        }
        if (places < session.getInscrits().size()) {
            throw new RegleException("Il y a déjà " + session.getInscrits().size() + " inscrits : gardez au moins autant de places.");
        }
        for (Session autre : sessions.trouverToutes()) {
            if (!autre.equals(session) && autre.getEtat() != Etat.ANNULEE && essai.chevauche(autre)) {
                if (formateur != null && formateur.equals(autre.getFormateur())) {
                    throw new RegleException(formateur.getNom() + " anime déjà la session " + autre.getCodeSession() + " à ces dates.");
                }
                session.getInscrits().stream().filter(autre.getInscrits()::contains).findFirst().ifPresent(a -> {
                    throw new RegleException(a.getNom() + " suit déjà la session " + autre.getCodeSession() + " à ces dates.");
                });
            }
        }
        session.setDates(debut, fin);
        session.setFormateur(formateur);
        session.setPlacesMax(places);
    }

    public void changerEtat(Session session, Etat etat) {
        if (etat == Etat.EN_COURS && session.getInscrits().isEmpty()) {
            throw new RegleException("Une session sans inscrit ne peut pas commencer.");
        }
        if (!session.changerEtat(etat)) {
            throw new RegleException("Une session « " + session.getEtat() + " » ne peut pas passer à « " + etat + " ».");
        }
    }

    public void supprimer(Session session) {
        if (session.getEtat() == Etat.TERMINEE || session.getEtat() == Etat.EN_COURS) {
            throw new RegleException("Une session commencée ou terminée fait partie de l'historique : elle ne se supprime pas.");
        }
        session.getInscrits().forEach(a -> a.retirerSession(session));
        sessions.supprimer(session.getCodeSession());
    }

    static void exigerNonClose(Session session) {
        if (session.getEtat() == Etat.TERMINEE || session.getEtat() == Etat.ANNULEE) {
            throw new RegleException("Cette session est close.");
        }
    }
}
