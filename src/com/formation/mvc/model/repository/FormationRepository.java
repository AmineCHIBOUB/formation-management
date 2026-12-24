package com.formation.mvc.model.repository;

import com.formation.mvc.model.metier.Formation;
import java.util.ArrayList;
import java.util.List;

public class FormationRepository {
    private static FormationRepository instance;

    private final List<Formation> formations = new ArrayList<>();

    private FormationRepository() {
    }

    public static FormationRepository getInstance() {
        if (instance == null) {
            instance = new FormationRepository();
        }
        return instance;
    }

    public void sauvegarder(Formation formation) {
        supprimer(formation.getCode());
        formations.add(formation);
    }

    public boolean supprimer(String code) {
        return formations.removeIf(f -> f.getCode().equals(code));
    }

    public Formation trouverParCode(String code) {
        return formations.stream().filter(f -> f.getCode().equals(code)).findFirst().orElse(null);
    }

    public List<Formation> trouverToutes() {
        return new ArrayList<>(formations);
    }

    public void vider() {
        formations.clear();
    }
}
