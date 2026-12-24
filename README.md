# Cursus, gestion de formations

Logiciel de bureau pour un **organisme de formation** : catalogue, sessions, inscriptions avec liste d'attente, formateurs et attestations. Écrit en Java et JavaFX, sans autre bibliothèque, pour mettre en pratique l'architecture **MVC** et les **design patterns** (Singleton, Factory, State, Observer).

![Tableau de bord](captures/tableau.png)

| Sessions | Une session et sa liste d'attente |
|---|---|
| ![Sessions](captures/sessions.png) | ![Session](captures/session.png) |

## Ce que fait l'application

- **Tableau de bord** : sessions à venir, taux de remplissage, et ce qui demande une action (session proche sans formateur, sans inscrit, date dépassée, liste d'attente longue)
- **Sessions** : dates, places, formateur, filtre par état et recherche ; l'interface ne propose que les changements d'état autorisés
- **Liste d'attente** : quand une place se libère, la première personne est inscrite automatiquement
- **Conflits de dates** : un apprenant ou un formateur ne peut pas être sur deux sessions en même temps
- **Attestations PDF** pour les inscrits d'une session terminée, et **export CSV** des inscriptions pour Excel
- **Historique** des inscriptions et des changements d'état
- **Thème clair ou sombre**

## Essayer

**Windows, sans rien installer** : [télécharger Cursus](https://github.com/AmineCHIBOUB/formation-management/releases/latest/download/Cursus-Windows.zip), décompresser le dossier, puis ouvrir `Cursus-demo.exe` pour essayer avec un organisme fictif, ou `Cursus.exe` pour partir de zéro. Java est inclus. Le logiciel n'est pas signé : Windows peut afficher un avertissement au premier lancement.

**Depuis le code** : installer un JDK 21 avec JavaFX (le plus simple est [Azul Zulu](https://www.azul.com/downloads/?package=jdk-fx), paquet « JDK FX »), puis :

```bat
run.bat --demo
```

ou `sh run.sh --demo` sous Linux et macOS. `--demo` ouvre un organisme fictif et n'enregistre rien ; sans cette option, l'application démarre avec vos données. Avec un JDK sans JavaFX, indiquer le SDK JavaFX dans la variable `JAVAFX_HOME`.

## Design patterns

| Pattern | Où | Rôle |
|---|---|---|
| **Singleton** | `Manager`, `FormationRepository`, `SessionRepository`, `JournalActivite` | Une seule source de données partagée par toute l'application |
| **Factory** | `FactoryFormation` | Crée une formation pré-remplie selon son type (Java, Web, Data, Autre) |
| **State** | `Etat` implémente `EtatSession` | Chaque état décide si l'on peut s'inscrire et vers quels états passer |
| **Observer** | `Session` est `Observable`, `JournalActivite` est `Observer` | Chaque événement d'une session est notifié et historisé |

### Cycle de vie d'une session (pattern State)

```mermaid
stateDiagram-v2
    [*] --> Ouverte
    Planifiee --> Ouverte
    Ouverte --> Planifiee
    Ouverte --> Pleine : plus de place
    Pleine --> Ouverte : une place se libère
    Ouverte --> Fermee
    Pleine --> Fermee
    Fermee --> Ouverte
    Ouverte --> EnCours
    Pleine --> EnCours
    Fermee --> EnCours
    EnCours --> Terminee
    Planifiee --> Annulee
    Ouverte --> Annulee
    Pleine --> Annulee
    Fermee --> Annulee
    EnCours --> Annulee
    Terminee --> [*]
    Annulee --> [*]
```

Règles appliquées par l'état courant :
- l'inscription directe n'est possible qu'en **Ouverte** ou **Planifiée** ;
- la mise en **liste d'attente** n'est possible qu'en **Pleine** ;
- **Terminée** et **Annulée** sont définitifs ;
- l'interface ne propose que les transitions autorisées depuis l'état courant.

### Diagramme de classes (modèle)

```mermaid
classDiagram
    class Observable {
        <<abstract>>
        +addObserver(Observer)
        +notifyObservers(String)
    }
    class Observer {
        <<interface>>
        +update(String)
    }
    class EtatSession {
        <<interface>>
        +peutInscrire() bool
        +peutMettreEnAttente() bool
        +getTransitionsPossibles() Set~Etat~
    }
    class Etat {
        <<enumeration>>
        OUVERTE PLANIFIEE PLEINE FERMEE
        EN_COURS TERMINEE ANNULEE
    }
    class Session {
        -codeSession
        -placesMax
        -debut
        -fin
        +chevauche(Session) bool
        +inscrire(Apprenant) bool
        +inscrireOuMettreEnAttente(Apprenant) ResultatInscription
        +desinscrire(Apprenant) bool
        +changerEtat(Etat) bool
    }
    class Formation {
        -code
        -titre
        -dureeHeures
    }
    class Apprenant {
        -nom
        -entreprise
    }
    class JournalActivite {
        +getDerniersEvenements(int)
    }

    Observable <|-- Session
    Observer <|.. JournalActivite
    EtatSession <|.. Etat
    Observable --> Observer : notifie
    Session --> Formation
    Session --> "0..1" Formateur
    Session --> Etat : état courant
    Session --> "*" Apprenant : inscrits
    Session --> "*" Apprenant : liste d'attente
```

## Architecture

```
src/com/formation/mvc/
  model/
    metier/      Formation, Session, Apprenant, Formateur, Etat
    patterns/    Manager (Singleton), FactoryFormation, Observable, Observer, EtatSession
    repository/  FormationRepository, SessionRepository
    service/     statistiques, exports CSV et PDF, journal, sauvegarde, données d'exemple
  controller/    vérifient les saisies et appliquent les règles ; une demande refusée lève RegleException
  view/          un fichier par écran, plus Ui et Formulaire pour les composants communs
test/            tests JUnit 5 du modèle et des contrôleurs
```

**Sauvegarde** : chaque changement est enregistré aussitôt dans `Cursus/donnees.dat`, dans le dossier de l'utilisateur (ou dans `data/donnees.dat` si un ancien fichier s'y trouve). L'écriture passe par un fichier temporaire, un fichier illisible est mis de côté sans être écrasé, et seules les classes de l'application peuvent être relues.

**Limite** : un seul poste à la fois, sans compte utilisateur. Le fichier de données n'est pas chiffré.

## Tests

```bat
run-tests.bat
```

23 tests : inscriptions et liste d'attente, états autorisés, conflits de dates, saisies refusées, indicateurs, sauvegarde et fichier abîmé, CSV et PDF. GitHub Actions les relance à chaque envoi.

## Crédits

Police [Schibsted Grotesk](https://github.com/schibsted/schibsted-grotesk) (licence OFL), icônes [Lucide](https://lucide.dev) (licence ISC). Les personnes et entreprises d'exemple sont fictives.

## Auteur

Amine CHIBOUB · [LinkedIn](https://www.linkedin.com/in/mohamed-amine-chiboub/) · [GitHub](https://github.com/AmineCHIBOUB)
