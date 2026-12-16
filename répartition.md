# Répartition des TP Jenkins

Projet : service Java de réservation de matériel (Java 17, Maven, JUnit 5).

## Vue d'ensemble

| TP | Sujet | Responsable | Dépend de | État |
|---|---|---|---|---|
| 1 | Créer et diagnostiquer un pipeline | Mouad | - | Fait |
| 2 | Tests et couverture | Btissam | TP 1 | En relecture (PR) |
| 3 | Vérifier une pull request | Mouad | TP 1 | À faire |
| 4 | Analyse SonarQube et Quality Gate | Hanane | TP 2 | Fait |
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

- [x] Installer les plugins JUnit et Coverage.
- [x] Publier `target/surefire-reports/TEST-*.xml` avec `junit` dans `post { always { } }`.
- [x] Provoquer une régression et ouvrir le détail du test dans Jenkins.
- [x] Ajouter JaCoCo au `pom.xml` (`prepare-agent`, puis `report` pendant `verify`).
- [x] Publier le rapport avec `recordCoverage` (lignes et branches).
- [x] Ajouter la méthode des réservations d'un matériel, puis ses tests.
- [x] Essayer un seuil qui échoue, corriger et justifier le seuil retenu.

**Preuves :** test en échec dans Jenkins, rapport JaCoCo, couverture avant et après.

Job `reservations-tp2` (Pipeline script from SCM, branche `feature/tp2-couverture`), Jenkins local sous Windows.

| Étape | Commit | Build | Résultat |
|---|---|---|---|
| Publication JUnit | `f64c6fe` | #4 | vert, 8 tests |
| Régression volontaire | `e9dddff` | #5 | rouge : `creneauxAdjacentsSontAutorises` (« Créneau déjà occupé ») |
| Correction | `424933d` | #6 | vert |
| JaCoCo dans le `pom.xml` | `40e39dd` | #7 | vert, `target/site/jacoco/jacoco.xml` produit |
| `recordCoverage` sans plugin Coverage | `8197f7c` | #8 | rouge : `No such DSL method 'recordCoverage'` |
| Plugin Coverage installé (même commit) | `8197f7c` | #9 | vert, mesure de référence |
| Méthode `reservationsDe` sans test | `d442b73` | #10 | vert, couverture en baisse |
| Tests de `reservationsDe` | `6bcd2d1` | #11 | vert, 10 tests |
| Seuil lignes 60 % | `6dd769c` | #12 | rouge : quality gate en échec (43,08 % < 60 %) |
| Seuils lignes 40 %, branches 60 % | `5e634cb` | #13 | vert, quality gate réussi |

**Couverture avant/après :**

| Build | Lignes | Branches |
|---|---|---|
| #9 (référence) | 40,32 % (25/62) | 61,54 % (16/26) |
| #10 (méthode sans test) | 38,46 % (25/65) | 61,54 % |
| #11 (avec tests) | 43,08 % (28/65) | 61,54 % |

La méthode ajoute 3 lignes non exécutées : les lignes baissent. Elle ne contient aucune condition : les branches ne bougent pas. Les deux tests (autre matériel exclu, liste vide) exécutent ces 3 lignes : 28/65.

**Seuil retenu :** lignes 40 %, branches 60 %, juste sous la valeur actuelle. La classe `Application` (serveur HTTP, 36 lignes sur 65) n'est pas testée, donc 60 % de lignes exigerait des tests d'intégration hors du périmètre du TP. Ce seuil bloque toute baisse : le build #10 (38,46 %) aurait été refusé.

**Diagnostic de l'environnement (Jenkins Windows) :**

- `jdk17` absent : JDK 17 installé et déclaré dans Tools.
- `Cannot run program "sh"` : Git `usr\bin` ajouté au PATH Windows, Jenkins redémarré ; `PATH+EXTRA` pour Maven.
- Installation de Java 17 : Jenkins (qui exige Java 21+) lancé avec le chemin complet du JDK 25.
- Téléchargement du plugin Coverage en échec (`UnknownHostException`) : connexion instable, réussi au second essai.

## TP 3 : pull request (Mouad)

**But :** vérifier le code avant qu'il n'arrive dans `main`.

- [ ] Créer un Multibranch Pipeline avec GitHub comme source.
- [ ] Vérifier que Jenkins trouve `main`.
- [ ] Ouvrir une PR contenant une régression, puis la corriger dans la même branche.
- [ ] Rendre le statut Jenkins obligatoire pour fusionner, si possible.
- [ ] Si le webhook ne peut pas joindre Jenkins (`localhost`), lancer l'indexation à la main et le préciser.

**Preuves :** PR rouge puis verte, mode de déclenchement observé.

## TP 4 : SonarQube (Hanane, fait)

**But :** bloquer la livraison si la qualité est insuffisante.

- [x] Utiliser le serveur SonarQube (`http://sonarqube:9000` sur Docker `ci-net`) et l'identifiant (`sonarqube-token`) dans Jenkins.
- [x] Lancer le scanner Maven (`org.sonarsource.scanner.maven:sonar-maven-plugin:4.0.0.4121:sonar`) dans `withSonarQubeEnv('SonarQube')`, après `mvn -B clean verify`.
- [x] Ajouter l'étape Quality Gate (`timeout`, `waitForQualityGate abortPipeline: true`) suivie d'une étape `Livraison (démo)`.
- [x] Configurer le webhook `http://jenkins:8080/sonarqube-webhook/`.
- [x] Ajouter du code sans test (bloqué), puis les tests (accepté).

**Preuves :** un verdict refusé, un verdict accepté et la condition responsable.

Job `reservations-tp4` (Pipeline script from SCM, branche `feature/tp4-sonarqube`), Jenkins 2.541.3 et SonarQube 9.9.8 LTS sous Docker (réseau `ci-net`).

| Étape | Commit | Build | Résultat |
|---|---|---|---|
| `Jenkinsfile` TP 4 sans serveur déclaré | `abdc50d` | #1 | rouge : serveur `SonarQube` non enregistré dans Jenkins |
| Préfixe `sonar:sonar` sans `<pluginGroups>` | `abdc50d` | #2 | rouge : `No plugin found for prefix 'sonar'` |
| Version explicite du scanner (`4.0.0.4121`) | `d4eea10` | #3 | vert, 10 tests, Quality Gate `Passed` |
| Méthodes `rechercher` + `statistiquesParMateriel` sans tests | `10e8543` | #5 | rouge : 10 tests OK, couverture 30,77 %, Quality Gate `Failed` (livraison bloquée) |
| Ajout des 4 tests unitaires (chevauchement dans un test) | `0d16103` | #7 | rouge : 1 test en échec |
| Correction du créneau de test | `d8ffa3d` | #8 | vert, 14 tests, lignes 59,34 %, branches 82,69 %, Quality Gate `Passed` |

**Diagnostic :**
- Le blocage sur le build `#5` provient de la condition *Coverage on New Code* de la Quality Gate SonarQube : les nouvelles méthodes ajoutaient plus de 20 lignes exécutables sans aucun test (0 % sur le nouveau code, 30,77 % au global), déclenchant `waitForQualityGate abortPipeline: true` et empêchant l'exécution de `Livraison (démo)`.
- Après ajout des 4 tests unitaires (`d8ffa3d`, build `#8`), les 14 tests passent, la couverture globale monte à 59,34 % (lignes) / 82,69 % (branches) — soit 67,8 % selon SonarQube — et la Quality Gate passe à `Passed`, autorisant la livraison.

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