package com.formation.mvc.model.service;

import static org.junit.jupiter.api.Assertions.*;

import com.formation.mvc.controller.InscriptionController;
import com.formation.mvc.controller.PersonneController;
import com.formation.mvc.controller.RegleException;
import com.formation.mvc.controller.SessionController;
import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Session;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FichiersTest {
    @TempDir
    Path dossier;
    private PersistanceService persistance;

    @BeforeEach
    void preparer() {
        persistance = new PersistanceService(dossier.resolve("donnees.dat"));
        persistance.vider();
        new DonneesExemple().remplir();
    }

    @Test
    void toutRevientApresUnRedemarrage() throws Exception {
        int evenements = JournalActivite.getInstance().getNombreEvenements();
        persistance.sauvegarder();
        persistance.vider();
        assertNull(persistance.charger());

        assertEquals(6, new SessionController().lister().size());
        assertEquals(evenements, JournalActivite.getInstance().getNombreEvenements());
        Session session = new SessionController().lister().get(0);
        Apprenant inscrit = session.getInscrits().get(0);
        assertSame(inscrit, new PersonneController().trouverApprenant(inscrit.getNom(), inscrit.getEntreprise()));
    }

    @Test
    void unFichierIllisibleEstMisDeCoteEtJamaisEcrase() throws Exception {
        Path fichier = dossier.resolve("donnees.dat");
        Files.writeString(fichier, "abîmé");
        Path copie = persistance.charger();
        assertEquals("abîmé", Files.readString(copie));
        persistance.sauvegarder();
        assertEquals("abîmé", Files.readString(copie));
    }

    @Test
    void uneClasseInconnueDansLeFichierEstRefusee() throws Exception {
        try (ObjectOutputStream sortie = new ObjectOutputStream(Files.newOutputStream(dossier.resolve("donnees.dat")))) {
            sortie.writeObject(new java.net.URL("http://example.com"));
        }
        assertNotNull(persistance.charger());
    }

    @Test
    void exportEtAttestation() throws Exception {
        InscriptionController inscriptions = new InscriptionController();
        new PersonneController().creerApprenant("=1+1", "Acme \"SA\"");
        Session derniere = new SessionController().lister().get(4);
        inscriptions.inscrire(derniere, new PersonneController().trouverApprenant("=1+1", "Acme \"SA\""));
        inscriptions.exporter(dossier.resolve("e.csv"));
        List<String> lignes = Files.readAllLines(dossier.resolve("e.csv"));
        assertTrue(lignes.stream().anyMatch(l -> l.contains("\"'=1+1\";\"Acme \"\"SA\"\"\"")));

        Session terminee = new SessionController().lister().get(0);
        inscriptions.attestation(terminee, terminee.getInscrits().get(0), dossier.resolve("a.pdf"));
        String pdf = new String(Files.readAllBytes(dossier.resolve("a.pdf")), StandardCharsets.ISO_8859_1);
        assertTrue(pdf.startsWith("%PDF-") && pdf.contains("(Camille Roux)") && pdf.endsWith("%%EOF\n"));
        assertThrows(RegleException.class, () -> inscriptions.attestation(derniere, derniere.getInscrits().get(0), dossier.resolve("b.pdf")));
    }
}
