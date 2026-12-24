package com.formation.mvc.controller;

import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.patterns.Manager;
import com.formation.mvc.model.repository.SessionRepository;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Apprenants et formateurs. */
public class PersonneController {
    private final Manager manager = Manager.getInstance();
    private final SessionRepository sessions = SessionRepository.getInstance();

    public List<Apprenant> apprenants() {
        return manager.getApprenants().stream().sorted(Comparator.comparing(Apprenant::getNom)).collect(Collectors.toList());
    }

    public List<Formateur> formateurs() {
        return manager.getFormateurs().stream().sorted(Comparator.comparing(Formateur::getNom)).collect(Collectors.toList());
    }

    public Apprenant trouverApprenant(String nom, String entreprise) {
        Apprenant cherche = new Apprenant(nom, entreprise);
        return manager.getApprenants().stream().filter(cherche::equals).findFirst().orElse(null);
    }

    public Apprenant creerApprenant(String nom, String entreprise) {
        Apprenant apprenant = new Apprenant(Saisie.texte(nom, "Le nom", 80), Saisie.texte(entreprise, "L'entreprise", 80));
        if (!manager.ajouterApprenant(apprenant)) {
            throw new RegleException(apprenant.getNom() + " est déjà dans la liste pour cette entreprise.");
        }
        return apprenant;
    }

    public Formateur creerFormateur(String nom, String specialite, String experience) {
        Formateur formateur = new Formateur(Saisie.texte(nom, "Le nom", 80), Saisie.texte(specialite, "La spécialité", 80), Saisie.entier(experience, "L'expérience", 0, 60));
        if (!manager.ajouterFormateur(formateur)) {
            throw new RegleException(formateur.getNom() + " est déjà dans la liste.");
        }
        return formateur;
    }

    /** Sessions où la personne est inscrite ou en attente. */
    public List<Session> sessionsDe(Apprenant apprenant) {
        return sessions.trouverToutes().stream().filter(s -> s.getInscrits().contains(apprenant) || s.getListeAttente().contains(apprenant)).collect(Collectors.toList());
    }

    public List<Session> sessionsDe(Formateur formateur) {
        return sessions.trouverToutes().stream().filter(s -> formateur.equals(s.getFormateur())).collect(Collectors.toList());
    }

    public void supprimer(Apprenant apprenant) {
        if (!sessionsDe(apprenant).isEmpty()) {
            throw new RegleException(apprenant.getNom() + " est lié à une session : désinscrivez-le d'abord. Les sessions terminées gardent leurs participants.");
        }
        manager.retirerApprenant(apprenant);
    }

    public void supprimer(Formateur formateur) {
        if (!sessionsDe(formateur).isEmpty()) {
            throw new RegleException(formateur.getNom() + " anime encore une session.");
        }
        manager.retirerFormateur(formateur);
    }
}
