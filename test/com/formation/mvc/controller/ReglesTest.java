package com.formation.mvc.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Etat;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.metier.Session.ResultatInscription;
import com.formation.mvc.model.service.DonneesExemple;
import com.formation.mvc.model.service.PersistanceService;
import com.formation.mvc.model.service.StatistiquesService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class ReglesTest {
    private static final LocalDate LUNDI = LocalDate.of(2027, 3, 1);

    private final FormationController formations = new FormationController();
    private final SessionController sessions = new SessionController();
    private final PersonneController personnes = new PersonneController();
    private final InscriptionController inscriptions = new InscriptionController();
    private Session session;
    private Apprenant alice;

    @BeforeEach
    void preparer() {
        new PersistanceService().vider();
        formations.creer("Java", "J1", "Java", "35");
        session = sessions.creer("S1", "J1", "1", LUNDI, LUNDI.plusDays(4), null);
        alice = personnes.creerApprenant("Alice", "Acme");
    }

    private static void refuse(String extrait, Executable action) {
        String message = assertThrows(RegleException.class, action).getMessage();
        assertTrue(message.contains(extrait), message);
    }

    @Test
    void lesSaisiesFaussesSontExpliquees() {
        refuse("déjà utilisé", () -> formations.creer("Web", " J1 ", "Autre", "10"));
        refuse("nombre entier", () -> formations.creer("Web", "W1", "Web", "dix"));
        refuse("entre 1 et", () -> formations.creer("Web", "W1", "Web", "-3"));
        refuse("à remplir", () -> personnes.creerApprenant("  ", "Acme"));
        refuse("déjà dans la liste", () -> personnes.creerApprenant("Alice", "Acme"));
        refuse("dans l'ordre", () -> sessions.creer("S2", "J1", "5", LUNDI, null, null));
        refuse("dans l'ordre", () -> sessions.creer("S2", "J1", "5", LUNDI, LUNDI.minusDays(1), null));
        refuse("Choisissez une formation", () -> sessions.creer("S2", null, "5", null, null, null));
        assertEquals(1, sessions.lister().size());
    }

    @Test
    void personneNEstADeuxEndroitsALaFois() {
        Formateur claire = personnes.creerFormateur("Claire", "Java", "5");
        sessions.modifier(session, "1", LUNDI, LUNDI.plusDays(4), claire);
        refuse("anime déjà", () -> sessions.creer("S2", "J1", "5", LUNDI.plusDays(4), LUNDI.plusDays(6), claire));
        Session suivante = sessions.creer("S2", "J1", "5", LUNDI.plusDays(5), LUNDI.plusDays(6), claire);

        inscriptions.inscrire(session, alice);
        inscriptions.inscrire(suivante, alice);
        Session enMemeTemps = sessions.creer("S3", "J1", "5", LUNDI, LUNDI, null);
        refuse("suit déjà", () -> inscriptions.inscrire(enMemeTemps, alice));
        refuse("suit déjà", () -> sessions.modifier(suivante, "5", LUNDI, LUNDI.plusDays(1), null));
        assertEquals(LUNDI.plusDays(5), suivante.getDebut()); // rien n'a bougé
        assertEquals(claire, suivante.getFormateur());
    }

    @Test
    void uneDesinscriptionFaitEntrerLePremierEnAttente() {
        Apprenant bob = personnes.creerApprenant("Bob", "Acme");
        assertEquals(ResultatInscription.INSCRIT, inscriptions.inscrire(session, alice));
        assertEquals(ResultatInscription.LISTE_ATTENTE, inscriptions.inscrire(session, bob));
        refuse("déjà dans cette session", () -> inscriptions.inscrire(session, bob));
        assertEquals(List.of(bob), inscriptions.desinscrire(session, alice));
        assertEquals(Etat.PLEINE, session.getEtat());
    }

    @Test
    void uneSessionCloseNeChangePlus() {
        refuse("sans inscrit", () -> sessions.changerEtat(session, Etat.EN_COURS));
        inscriptions.inscrire(session, alice);
        sessions.changerEtat(session, Etat.EN_COURS);
        refuse("fait partie de l'historique", () -> sessions.supprimer(session));
        sessions.changerEtat(session, Etat.TERMINEE);
        refuse("close", () -> inscriptions.desinscrire(session, alice));
        refuse("close", () -> sessions.modifier(session, "9", null, null, null));
        refuse("lié à une session", () -> personnes.supprimer(alice));
        refuse("1 session", () -> formations.supprimer(formations.lister().get(0)));
    }

    @Test
    void placesInsuffisantes() {
        sessions.modifier(session, "2", LUNDI, LUNDI, null);
        inscriptions.inscrire(session, alice);
        inscriptions.inscrire(session, personnes.creerApprenant("Bob", "Acme"));
        refuse("déjà 2 inscrits", () -> sessions.modifier(session, "1", LUNDI, LUNDI, null));
        Apprenant chloe = personnes.creerApprenant("Chloé", "Acme");
        inscriptions.inscrire(session, chloe);
        sessions.modifier(session, "3", LUNDI, LUNDI, null);
        assertTrue(session.getInscrits().contains(chloe));
    }

    @Test
    void exempleEtIndicateurs() {
        new PersistanceService().vider();
        new DonneesExemple().remplir();
        StatistiquesService stats = new StatistiquesService();
        assertEquals(5, stats.actives().size());
        assertEquals(16, stats.inscrits());
        assertEquals(3, stats.enAttente());
        assertEquals(100.0 * 16 / 38, stats.tauxRemplissage(), 0.001);
        assertEquals("JAVA-01", stats.inscritsParFormation(5).keySet().iterator().next().getCode());
        List<StatistiquesService.Alerte> alertes = stats.alertes(LocalDate.now());
        assertTrue(alertes.stream().anyMatch(a -> a.raison.equals("sans formateur")));
        assertTrue(alertes.stream().anyMatch(a -> a.raison.equals("3 en attente")));
        new PersistanceService().vider();
        assertEquals(0, stats.tauxRemplissage());
    }
}
