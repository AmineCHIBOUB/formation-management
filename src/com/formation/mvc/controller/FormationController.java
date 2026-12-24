package com.formation.mvc.controller;

import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.patterns.FactoryFormation;
import com.formation.mvc.model.repository.FormationRepository;
import com.formation.mvc.model.repository.SessionRepository;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class FormationController {
    private final FormationRepository formations = FormationRepository.getInstance();
    private final SessionRepository sessions = SessionRepository.getInstance();
    private final FactoryFormation fabrique = new FactoryFormation();

    public List<Formation> lister() {
        return formations.trouverToutes().stream().sorted(Comparator.comparing(Formation::getCode)).collect(Collectors.toList());
    }

    public List<String> types() {
        return fabrique.getTypes();
    }

    public Formation creer(String type, String code, String titre, String duree) {
        String c = Saisie.texte(code, "Le code", 20);
        if (formations.trouverParCode(c) != null) {
            throw new RegleException("Le code " + c + " est déjà utilisé.");
        }
        Formation formation = fabrique.creerFormation(type, c, Saisie.texte(titre, "Le titre", 100), Saisie.entier(duree, "La durée", 1, 2000));
        formations.sauvegarder(formation);
        return formation;
    }

    /** options : une par ligne */
    public void modifier(Formation formation, String titre, String duree, String options) {
        String t = Saisie.texte(titre, "Le titre", 100);
        int d = Saisie.entier(duree, "La durée", 1, 2000);
        formation.setTitre(t);
        formation.setDureeHeures(d);
        formation.getOptions().forEach(formation::supprimerOption);
        options.lines().map(String::trim).filter(o -> !o.isEmpty()).forEach(formation::ajouterOption);
    }

    public void supprimer(Formation formation) {
        int nombre = sessions.trouverParFormation(formation).size();
        if (nombre > 0) {
            throw new RegleException("Cette formation a " + nombre + (nombre > 1 ? " sessions" : " session") + " : supprimez-les d'abord.");
        }
        formations.supprimer(formation.getCode());
    }
}
