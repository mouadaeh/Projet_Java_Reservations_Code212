# Répartition des TP Jenkins

Projet : service Java de réservation de matériel (Java 17, Maven, JUnit 5).

## Vue d'ensemble

| TP | Sujet | Responsable | Dépend de | État |
|---|---|---|---|---|
| 1 | Créer et diagnostiquer un pipeline | Mouad | - | Fait |
| 2 | Tests et couverture | Btissam | TP 1 | À faire |
| 3 | Vérifier une pull request | Mouad | TP 1 | À faire |
| 4 | Analyse SonarQube et Quality Gate | Hanane | TP 2 | À faire |
| 5 | Deux JDK en parallèle | Soufian | TP 2 | À faire |
| 6 | Promouvoir le JAR validé | Btissam | TP 3 (et TP 4 pour le Quality Gate) | À faire |

Ordre conseillé : TP 2 et TP 3, puis TP 4 et TP 5 en parallèle, puis TP 6.

## Règles communes

- Une tâche = une branche (`feature/tp2-couverture`) = une pull request.
- Aucun push direct sur `main` à partir du TP 2.
- Une PR est fusionnée après un build vert et la relecture d'un autre membre.
- Messages de commit : `feat:`, `fix:`, `test:`, `ci:`, `docs:`.
- Avant de modifier le `Jenkinsfile`, prévenir l'équipe (risque de conflit).
- Aucun mot de passe ni jeton dans Git : utiliser Jenkins Credentials.
- Chaque Jenkins doit déclarer un JDK nommé `jdk17` (Manage Jenkins > Tools).

## TP 1 : premier pipeline (Mouad, fait)

**But :** Jenkins récupère le code, compile et teste automatiquement.

- Job `reservations-ci` (Pipeline script from SCM, branche `main`).
- Problème rencontré : `release version 17 not supported` avec le Java du Jenkins snap. Solution : outil `jdk17` déclaré dans Jenkins et demandé dans le `Jenkinsfile`.
- Régression : `creneauxAdjacentsSontAutorises` en échec, puis correction.

| Étape | Commit | Build | Résultat |
|---|---|---|---|
| Version correcte | `630cccf` | à compléter | vert |
| Régression | `d786fca` | à compléter | rouge |
| Correction | à compléter | à compléter | vert |

## TP 2 : tests et couverture (Btissam)

**But :** voir dans Jenkins quels tests échouent et quelle part du code est testée.

- [ ] Installer les plugins JUnit et Coverage.
- [ ] Publier `target/surefire-reports/TEST-*.xml` avec `junit` dans `post { always { } }`.
- [ ] Provoquer une régression et ouvrir le détail du test dans Jenkins.
- [ ] Ajouter JaCoCo au `pom.xml` (`prepare-agent`, puis `report` pendant `verify`).
- [ ] Publier le rapport avec `recordCoverage` (lignes et branches).
- [ ] Ajouter la méthode des réservations d'un matériel, puis ses tests.
- [ ] Essayer un seuil qui échoue, corriger et justifier le seuil retenu.

**Preuves :** test en échec dans Jenkins, rapport JaCoCo, couverture avant et après.

## TP 3 : pull request (Mouad)

**But :** vérifier le code avant qu'il n'arrive dans `main`.

- [ ] Créer un Multibranch Pipeline avec GitHub comme source.
- [ ] Vérifier que Jenkins trouve `main`.
- [ ] Ouvrir une PR contenant une régression, puis la corriger dans la même branche.
- [ ] Rendre le statut Jenkins obligatoire pour fusionner, si possible.
- [ ] Si le webhook ne peut pas joindre Jenkins (`localhost`), lancer l'indexation à la main et le préciser.

**Preuves :** PR rouge puis verte, mode de déclenchement observé.

## TP 4 : SonarQube (Hanane)

**But :** bloquer la livraison si la qualité est insuffisante.

- [ ] Utiliser le serveur SonarQube et l'identifiant indiqués par l'encadrant.
- [ ] Lancer le scanner Maven dans `withSonarQubeEnv`, après `mvn clean verify`.
- [ ] Ajouter l'étape Quality Gate (`timeout`, `waitForQualityGate abortPipeline: true`).
- [ ] Configurer le webhook `/sonarqube-webhook/`.
- [ ] Ajouter du code sans test (bloqué), puis les tests (accepté).

**Preuves :** un verdict refusé, un verdict accepté et la condition responsable.

## TP 5 : deux JDK en parallèle (Soufian)

**But :** vérifier que le projet fonctionne avec les JDK 17 et 21.

- [ ] Construire le même commit dans deux images Maven (Docker).
- [ ] Relever `java -version` et `mvn -version`.
- [ ] Lancer deux branches parallèles avec des workspaces distincts.
- [ ] Publier les rapports JUnit par version de JDK.
- [ ] Comparer la durée avec une exécution séquentielle (préciser le cache).

**Preuves :** deux rapports de tests et la comparaison des temps.

## TP 6 : promotion du JAR (Btissam)

**But :** livrer exactement le JAR qui a été testé, après approbation.

- [ ] Archiver le JAR avec `fingerprint: true` et relever son SHA-256.
- [ ] Ajouter une approbation limitée dans le temps, sur `main` seulement.
- [ ] Lancer le JAR et vérifier que `/health` renvoie 200 et `ok`.
- [ ] Arrêter le processus en sortie, même en cas d'échec.
- [ ] Tester le refus ou l'expiration.

**Preuves :** JAR lancé après approbation, PR non livrée, refus sans lancement.

## Une tâche est terminée quand

- le build est vert ;
- la PR est relue et fusionnée ;
- les preuves sont notées : nom du job, numéro du build, SHA, captures et explication.

## Barème

| Part | Critère |
|---|---|
| 40 % | Fonctionnement du pipeline et plugins |
| 30 % | Cas réussi et cas bloqué, avec preuves |
| 20 % | Diagnostic et justification des choix |
| 10 % | Lisibilité du Jenkinsfile et traçabilité |

Chaque membre doit pouvoir expliquer tous les TP.