package com.formation.mvc.model.repository;

import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.service.JournalActivite;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class SessionRepository {
    private static SessionRepository instance;

    private final List<Session> sessions = new ArrayList<>();

    private SessionRepository() {
    }

    public static SessionRepository getInstance() {
        if (instance == null) {
            instance = new SessionRepository();
        }
        return instance;
    }

    public void sauvegarder(Session session) {
        supprimer(session.getCodeSession());
        sessions.add(session);
        // chaque session enregistrée est observée par le journal d'activité
        session.addObserver(JournalActivite.getInstance());
    }

    public boolean supprimer(String codeSession) {
        return sessions.removeIf(s -> s.getCodeSession().equals(codeSession));
    }

    public Session trouverParCode(String codeSession) {
        return sessions.stream().filter(s -> s.getCodeSession().equals(codeSession)).findFirst().orElse(null);
    }

    public List<Session> trouverToutes() {
        return new ArrayList<>(sessions);
    }

    public List<Session> trouverParFormation(Formation formation) {
        return sessions.stream().filter(s -> s.getFormation().equals(formation)).collect(Collectors.toList());
    }

    public void vider() {
        sessions.clear();
    }
}
