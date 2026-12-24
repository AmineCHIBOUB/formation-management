package com.formation.mvc.model.patterns;

import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Formateur;
import java.util.ArrayList;
import java.util.List;

/** Pattern Singleton : les personnes, partagées par toute l'application. */
public class Manager {
    private static Manager instance;

    private final List<Apprenant> apprenants = new ArrayList<>();
    private final List<Formateur> formateurs = new ArrayList<>();

    private Manager() {
    }

    public static Manager getInstance() {
        if (instance == null) {
            instance = new Manager();
        }
        return instance;
    }

    /** Renvoie faux si la personne existe déjà. */
    public boolean ajouterApprenant(Apprenant apprenant) {
        return !apprenants.contains(apprenant) && apprenants.add(apprenant);
    }

    public boolean retirerApprenant(Apprenant apprenant) {
        return apprenants.remove(apprenant);
    }

    public List<Apprenant> getApprenants() {
        return new ArrayList<>(apprenants);
    }

    public boolean ajouterFormateur(Formateur formateur) {
        return !formateurs.contains(formateur) && formateurs.add(formateur);
    }

    public boolean retirerFormateur(Formateur formateur) {
        return formateurs.remove(formateur);
    }

    public List<Formateur> getFormateurs() {
        return new ArrayList<>(formateurs);
    }

    public void vider() {
        apprenants.clear();
        formateurs.clear();
    }
}
