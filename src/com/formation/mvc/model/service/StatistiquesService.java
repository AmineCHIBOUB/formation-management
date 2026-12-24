package com.formation.mvc.model.service;

import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.repository.SessionRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Indicateurs du tableau de bord. Les sessions annulées ne comptent jamais. */
public class StatistiquesService {
    /** Une session à surveiller, et pourquoi. */
    public static class Alerte {
        public final Session session;
        public final String raison;

        Alerte(Session session, String raison) {
            this.session = session;
            this.raison = raison;
        }
    }

    private final SessionRepository sessionRepo = SessionRepository.getInstance();

    /** Sessions ni terminées ni annulées. */
    public List<Session> actives() {
        return sessionRepo.trouverToutes().stream().filter(s -> s.getEtat() != Etat.TERMINEE && s.getEtat() != Etat.ANNULEE).collect(Collectors.toList());
    }

    public int inscrits() {
        return actives().stream().mapToInt(s -> s.getInscrits().size()).sum();
    }

    public int enAttente() {
        return actives().stream().mapToInt(s -> s.getListeAttente().size()).sum();
    }

    /** Places prises sur l'ensemble des places, et non moyenne des taux : une petite session ne pèse pas autant qu'une grande. */
    public double tauxRemplissage() {
        int places = actives().stream().mapToInt(Session::getPlacesMax).sum();
        return places == 0 ? 0 : 100.0 * inscrits() / places;
    }

    public List<Session> prochaines(LocalDate aujourdhui, int nombre) {
        return actives().stream().filter(s -> s.getDebut() != null && !s.getFin().isBefore(aujourdhui))
                .sorted(Comparator.comparing(Session::getDebut)).limit(nombre).collect(Collectors.toList());
    }

    /** Inscrits par formation, de la plus demandée à la moins demandée. */
    public Map<Formation, Integer> inscritsParFormation(int nombre) {
        Map<Formation, Integer> totaux = new LinkedHashMap<>();
        for (Session s : sessionRepo.trouverToutes()) {
            if (s.getEtat() != Etat.ANNULEE && !s.getInscrits().isEmpty()) {
                totaux.merge(s.getFormation(), s.getInscrits().size(), Integer::sum);
            }
        }
        Map<Formation, Integer> classement = new LinkedHashMap<>();
        totaux.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(nombre).forEach(e -> classement.put(e.getKey(), e.getValue()));
        return classement;
    }

    public List<Alerte> alertes(LocalDate aujourdhui) {
        List<Alerte> alertes = new ArrayList<>();
        for (Session s : actives()) {
            boolean proche = s.getDebut() != null && s.getEtat() != Etat.EN_COURS && s.getDebut().isBefore(aujourdhui.plusDays(15));
            if (s.getEtat() != Etat.EN_COURS && s.getDebut() != null && s.getDebut().isBefore(aujourdhui)) {
                alertes.add(new Alerte(s, "date de début passée"));
            } else if (s.getEtat() == Etat.EN_COURS && s.getFin() != null && s.getFin().isBefore(aujourdhui)) {
                alertes.add(new Alerte(s, "à terminer"));
            } else if (proche && s.getFormateur() == null) {
                alertes.add(new Alerte(s, "sans formateur"));
            } else if (proche && s.getInscrits().isEmpty()) {
                alertes.add(new Alerte(s, "aucun inscrit"));
            } else if (s.getListeAttente().size() >= 3) {
                alertes.add(new Alerte(s, s.getListeAttente().size() + " en attente"));
            }
        }
        return alertes;
    }
}
