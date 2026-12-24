package com.formation.mvc.model.patterns;

import com.formation.mvc.model.metier.Formation;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pattern Factory : crée une formation avec le programme habituel de son type. */
public class FactoryFormation {
    private static final Map<String, List<String>> PROGRAMMES = new LinkedHashMap<>();

    static {
        PROGRAMMES.put("Java", List.of("Programmation orientée objet", "Spring Framework"));
        PROGRAMMES.put("Web", List.of("HTML et CSS", "JavaScript", "React"));
        PROGRAMMES.put("Data", List.of("SQL", "Analyse de données"));
        PROGRAMMES.put("Autre", List.of());
    }

    public List<String> getTypes() {
        return List.copyOf(PROGRAMMES.keySet());
    }

    public Formation creerFormation(String type, String code, String titre, int duree) {
        Formation formation = new Formation(code, titre, duree);
        PROGRAMMES.getOrDefault(type, List.of()).forEach(formation::ajouterOption);
        return formation;
    }
}
