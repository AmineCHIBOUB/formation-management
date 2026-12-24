package com.formation.mvc.controller;

import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.metier.Session.ResultatInscription;
import com.formation.mvc.model.repository.SessionRepository;
import com.formation.mvc.model.service.ExportService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

public class InscriptionController {
    private final SessionRepository sessions = SessionRepository.getInstance();
    private final ExportService exports = new ExportService();

    /** Inscrit, ou place en liste d'attente si la session est pleine. */
    public ResultatInscription inscrire(Session session, Apprenant apprenant) {
        if (apprenant == null) {
            throw new RegleException("Choisissez un apprenant.");
        }
        if (session.getInscrits().contains(apprenant) || session.getListeAttente().contains(apprenant)) {
            throw new RegleException(apprenant.getNom() + " est déjà dans cette session.");
        }
        for (Session autre : sessions.trouverToutes()) {
            if (!autre.equals(session) && autre.getEtat() != Etat.ANNULEE && autre.getInscrits().contains(apprenant) && session.chevauche(autre)) {
                throw new RegleException(apprenant.getNom() + " suit déjà la session " + autre.getCodeSession() + " à ces dates.");
            }
        }
        ResultatInscription resultat = session.inscrireOuMettreEnAttente(apprenant);
        if (resultat == ResultatInscription.REFUSE) {
            throw new RegleException("Une session « " + session.getEtat() + " » n'accepte pas d'inscription" + (session.getPlacesRestantes() == 0 ? ", et elle est complète." : "."));
        }
        return resultat;
    }

    /** Renvoie les personnes passées de la liste d'attente aux inscrits. */
    public List<Apprenant> desinscrire(Session session, Apprenant apprenant) {
        SessionController.exigerNonClose(session);
        List<Apprenant> attente = session.getListeAttente();
        session.desinscrire(apprenant);
        return attente.stream().filter(session.getInscrits()::contains).collect(Collectors.toList());
    }

    public void attestation(Session session, Apprenant apprenant, Path fichier) throws IOException {
        if (session.getEtat() != Etat.TERMINEE || !session.getInscrits().contains(apprenant)) {
            throw new RegleException("L'attestation est disponible quand la session est terminée.");
        }
        exports.genererAttestation(apprenant, session, fichier);
    }

    public void exporter(Path fichier) throws IOException {
        exports.exporterInscriptions(new SessionController().lister(), fichier);
    }
}
