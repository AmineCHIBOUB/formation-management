package com.formation.mvc.model.service;

import com.formation.mvc.model.metier.Apprenant;
import com.formation.mvc.model.metier.Formateur;
import com.formation.mvc.model.metier.Formation;
import com.formation.mvc.model.metier.Session;
import com.formation.mvc.model.patterns.Manager;
import com.formation.mvc.model.repository.FormationRepository;
import com.formation.mvc.model.repository.SessionRepository;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sauvegarde et rechargement de toutes les données dans un seul fichier.
 * Tout est écrit d'un bloc pour conserver les liens entre objets :
 * un apprenant inscrit à une session reste le même objet après rechargement.
 */
public class PersistanceService {
    // seules nos classes et quelques classes de Java peuvent être relues depuis le fichier
    private static final ObjectInputFilter FILTRE = ObjectInputFilter.Config.createFilter("com.formation.mvc.**;java.util.*;java.time.*;java.lang.*;!*");

    /** Contenu du fichier de sauvegarde. */
    private static class Donnees implements Serializable {
        private static final long serialVersionUID = 1L;
        List<Formation> formations;
        List<Session> sessions;
        List<Apprenant> apprenants;
        List<Formateur> formateurs;
        List<String> journal;
    }

    private final FormationRepository formationRepo = FormationRepository.getInstance();
    private final SessionRepository sessionRepo = SessionRepository.getInstance();
    private final Manager manager = Manager.getInstance();
    private final JournalActivite journal = JournalActivite.getInstance();
    private final Path fichier;

    public PersistanceService() {
        this(emplacement());
    }

    /** Le dossier de l'utilisateur, toujours accessible en écriture ; ou l'ancien fichier, à côté du programme, s'il existe. */
    private static Path emplacement() {
        Path ancien = Path.of("data", "donnees.dat");
        return Files.exists(ancien) ? ancien : Path.of(System.getProperty("user.home"), "Cursus", "donnees.dat");
    }

    public PersistanceService(Path fichier) {
        this.fichier = fichier;
    }

    /** Écrit dans un fichier temporaire puis le met en place : une panne n'abîme pas l'ancienne sauvegarde. */
    public void sauvegarder() throws IOException {
        Donnees donnees = new Donnees();
        donnees.formations = formationRepo.trouverToutes();
        donnees.sessions = sessionRepo.trouverToutes();
        donnees.apprenants = manager.getApprenants();
        donnees.formateurs = manager.getFormateurs();
        List<String> evenements = new ArrayList<>(journal.getDerniersEvenements(Integer.MAX_VALUE));
        Collections.reverse(evenements);
        donnees.journal = evenements;

        Files.createDirectories(fichier.toAbsolutePath().getParent());
        Path temporaire = fichier.resolveSibling(fichier.getFileName() + ".tmp");
        try (ObjectOutputStream sortie = new ObjectOutputStream(Files.newOutputStream(temporaire))) {
            sortie.writeObject(donnees);
        }
        Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Recharge les données. Un fichier illisible est mis de côté sous un autre nom,
     * jamais écrasé, et son nouveau chemin est renvoyé ; sinon renvoie null.
     */
    public Path charger() throws IOException {
        if (!Files.exists(fichier)) {
            return null;
        }
        Donnees donnees;
        try (ObjectInputStream entree = new ObjectInputStream(Files.newInputStream(fichier))) {
            entree.setObjectInputFilter(FILTRE);
            donnees = (Donnees) entree.readObject();
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            return Files.move(fichier, fichier.resolveSibling("donnees-illisibles-" + date + ".dat"));
        }
        vider();
        donnees.formations.forEach(formationRepo::sauvegarder);
        donnees.sessions.forEach(sessionRepo::sauvegarder); // le repository rattache le journal d'activité
        donnees.apprenants.forEach(manager::ajouterApprenant);
        donnees.formateurs.forEach(manager::ajouterFormateur);
        journal.restaurer(donnees.journal == null ? List.of() : donnees.journal);
        return null;
    }

    public void vider() {
        formationRepo.vider();
        sessionRepo.vider();
        manager.vider();
        journal.restaurer(List.of());
    }
}
