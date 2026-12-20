# Répartition du projet 02 : Code 212 Projets

Base de travail : notre dépôt `Projet_Java_Reservations_Code212` (Java 17, Maven, Jenkins).
Source : `Enonce_Classe_Projet_02_Code212_Projets.pdf`.

**Principe :** le service de réservation est le projet suivi. On ajoute dans le même dépôt un module de soumissions (`ma.uca.code212.soumissions`) qui enregistre ses versions V1, V2 et V3, chacune liée à un vrai commit.

## Vue d'ensemble

| Chantier | Sujet | Responsable | Dépend de | État |
|---|---|---|---|---|
| 01 | Persister et tester avec PostgreSQL | Btissam | Socle | À faire |
| 02 | Vérifier le contrat du résultat de build (Pact) | Btissam | Socle | À faire |
| 03 | Contrôler la provenance de l'image | Hanane | 01 et 02 | À faire |
| 04 | Déployer et restaurer avec GitOps | Mouad | 03 | À faire |
| 05 | Bloquer une version dégradée | Soufian | 03 | À faire |
| 06 | Mesurer le délai et la fréquence de livraison | Soufian | 01 à 05 | À faire |

| Membre | Chantiers | Travail commun |
|---|---|---|
| Mouad | 04 | Socle : fusion du TP 5, modèle des soumissions |
| Hanane | 03 | Assemblage du rapport PDF et du README |
| Btissam | 01 puis 02 | - |
| Soufian | 05 puis 06 | - |

Le travail commun compte : les six chantiers valent 12 points, le workflow Java 4 et le rapport 4.

## Ce qui existe et ce qui manque

| Élément | Dans notre dépôt | Qui s'en charge |
|---|---|---|
| Route `/health` | Oui, répond `ok` | - |
| Tests JUnit | Oui, 14 sur les réservations et 15 sur les soumissions | - |
| `Jenkinsfile` | Oui : JDK 17/21, JaCoCo, SonarQube, Quality Gate | Chacun ajoute son étape |
| Modèle des soumissions et ses états | Oui, ajouté par le socle | Mouad |
| Démonstration V1/V2 | Oui, ajoutée par le socle | Mouad |
| `Dockerfile` | **Non** | Hanane (03) |
| CSV d'événements d'exemple | **Non** | Soufian (06) |

## Socle (Mouad, avant tout le reste)

- [x] Fusionner `feature/tp5-jdk-parallele` dans `main` par PR (PR #4). Chacun doit encore mettre son `main` à jour.
- [x] Créer `Soumission` : projet, révision, SHA, statut, build, digest, label.
- [x] Créer les états et leurs transitions : `VERIFYING`, `TO_FIX`, `VERIFIED`, `DEPLOYING`, `READY`, `DEPLOY_FAILED`.
- [x] Refuser les transitions interdites : label hors de `READY`, résultat d'un autre SHA, digest différent du digest approuvé.
- [x] Écrire les tests JUnit et une démonstration V1/V2 en mémoire.
- [x] Fusionner la PR #5 de `feature/socle-soumissions` (commit de fusion `00ad035`), build Jenkins vert.

**Preuves du socle** (job `reservations-pr`, PR-5) :

| Build | Commit | Résultat |
|---|---|---|
| #1 | `d0b07fc` | annulé : le webhook SonarQube visait une ancienne adresse de Jenkins |
| #2 et #3 | `d0b07fc` | rouge : 29 tests réussis, Quality Gate refusée (2 problèmes de nommage), livraison non exécutée |
| #4 | `a20c6dc` | vert : 29 tests réussis, Quality Gate `OK`, livraison autorisée |

**Où se brancher :**
- **01 :** écrire une classe PostgreSQL qui implémente `DepotSoumissions` (la version en mémoire est `DepotSoumissionsMemoire`).
- **02 :** l'adaptateur Pact renvoie un `ResultatBuild` (`commit`, `buildNumber`, `passed`). Le test métier demandé existe déjà : `refuseLeBuildDUnAutreCommit`.
- **03 :** `ServiceSoumissions.autoriser(projet, revision, digest)` enregistre le digest approuvé.
- **04 et 05 :** `enregistrerRecette(projet, revision, digestObserve, sain)` donne `READY` ou `DEPLOY_FAILED`.

## Ordre de travail

1. Socle (Mouad).
2. 01 puis 02 (Btissam). Pendant ce temps, Hanane prépare le `Dockerfile` et le registre, Mouad les manifestes, Soufian le script et le CSV du 06.
3. 03 (Hanane), en priorité : il débloque 04 et 05.
4. 04 (Mouad) et 05 (Soufian) en parallèle.
5. 06 (Soufian), puis rapport final ensemble.

## Parcours V1, V2, V3

| Version | États | Chantier |
|---|---|---|
| V1 (commit avec un test en échec) | `VERIFYING` → `TO_FIX` | 01 |
| V2 (commit corrigé) | `VERIFYING` → `VERIFIED` | 01 et 02 |
| V2 | → `DEPLOYING`, digest approuvé | 03 |
| V2 | → `READY`, puis Product Label | 04 |
| V3 (variante ralentie) | → `DEPLOY_FAILED` | 05 |

## Chantier 01 : PostgreSQL (Btissam)

**But :** enregistrer les soumissions et prouver que la persistance est vraiment testée.

- [ ] Ajouter PostgreSQL, Flyway et Testcontainers au `pom.xml`.
- [ ] Créer `src/main/resources/db/migration/V1__soumissions.sql` : SHA, statut, build, digest, unicité projet/révision.
- [ ] Écrire le dépôt de soumissions ; V1 et V2 sont deux lignes distinctes.
- [ ] Tester : build d'un autre SHA refusé, même résultat reçu deux fois sans effet supplémentaire.
- [ ] Publier aussi `target/failsafe-reports/TEST-*.xml` dans Jenkins.
- [ ] Casser la migration (build rouge, pas de livraison), la rétablir, relancer la même suite.

**Attention dans notre projet :**
- Le `Jenkinsfile` lance `mvn clean verify` trois fois (JDK 17, JDK 21, SonarQube), et les conteneurs Maven n'ont pas accès à Docker : Testcontainers y échouerait. Mettre ces tests dans un profil Maven, lancé dans une étape à part sur un agent qui a Docker.
- Le JAR actuel n'embarque aucune dépendance. Avec PostgreSQL et Flyway, il faut les inclure (par exemple avec `maven-shade-plugin`), sinon `java -jar` ne les trouvera pas.

**Preuves :** rapport rouge, rapport vert, nom du test ou de la migration en cause.

## Chantier 02 : contrat Pact (Btissam)

**But :** un changement de format du résultat de build bloque la promotion.

- [ ] Écrire l'adaptateur consommateur et un petit fournisseur HTTP de test (même `HttpServer` que dans `Application`).
- [ ] Contractualiser un GET qui renvoie `commit`, `buildNumber` et `passed`.
- [ ] Ajouter au `Jenkinsfile` une étape Pact avant `Livraison (démo)`.
- [ ] Retirer `commit` du fournisseur : étape rouge, livraison non exécutée. Puis le rétablir.
- [ ] Garder un test métier séparé qui refuse un SHA différent de celui de la soumission.

**Preuves :** Pact rouge avec le champ manquant, Pact vert, étape de livraison non exécutée.

## Chantier 03 : provenance de l'image (Hanane)

**But :** prouver que l'image contrôlée est celle du build validé.

- [ ] Rendre l'adresse d'écoute configurable dans `Application` : elle est fixée à `127.0.0.1`, donc le service serait injoignable depuis l'extérieur du conteneur.
- [ ] Écrire le `Dockerfile` (JRE 17 et le JAR produit par `mvn clean verify`).
- [ ] Remplacer `Livraison (démo)` : publier l'image avec le SHA du commit en tag, relever son digest.
- [ ] Produire un SBOM CycloneDX et préciser son périmètre (image ou JAR).
- [ ] Créer une attestation liant SHA, build et digest (ou le manifeste de provenance prévu par l'énoncé, en documentant la variante).
- [ ] Vérifier le digest avant promotion ; soumettre une autre image pour provoquer un refus.
- [ ] Donner les digests de deux versions à Mouad (retour arrière, 04) et l'image à Soufian (05).

**Preuves :** digest publié, SBOM, journal du cas accepté et du cas refusé.

## Chantier 04 : GitOps (Mouad)

**But :** déployer par Git et revenir à la version précédente de façon reproductible.

- [ ] Écrire les manifestes dans `deploy/recette/` : sonde sur `/health`, image déclarée par digest.
- [ ] Proposer le changement de digest par PR, fusionnée seulement après vérification.
- [ ] Synchroniser avec Argo CD ; relever la révision Git et l'image réellement lancée.
- [ ] Remettre l'ancien digest dans Git ; revérifier la santé et l'image.

**Sans cluster (accepté par l'énoncé) :** diff des manifestes et résultat observé en recette locale.

**Preuves :** les deux révisions et le retour à l'image précédente.

## Chantier 05 : version dégradée (Soufian)

**But :** arrêter une version trop lente avec une règle chiffrée.

- [ ] Fixer avant la mesure : métrique (par exemple latence p95 de `/materiels`), seuil, durée, nombre minimal de requêtes.
- [ ] Ajouter dans `Application` un délai de réponse réglable, nul par défaut.
- [ ] Mesurer la version stable et la version ralentie sous la même charge.
- [ ] Appliquer le seuil : la version ralentie est arrêtée, la stable répond toujours.

**Sans cluster (accepté par l'énoncé) :** deux conteneurs locaux ; écrire clairement que c'est une simulation du déploiement progressif.

**Preuves :** mesures des deux cas, seuil, décision, mode réellement exécuté.

## Chantier 06 : délai et fréquence (Soufian)

**But :** un calcul que le correcteur peut refaire.

- [ ] Recréer un petit CSV d'exemple (V1 non livrée, V2 livrée en 13 minutes) et indiquer dans le rapport qu'il est reconstitué.
- [ ] Écrire le script et vérifier qu'il trouve 13 minutes pour V2 et exclut V1.
- [ ] Exporter nos événements : commit, build et déploiement sous le même identifiant de révision.
- [ ] Calculer le délai commit-recette (versions livrées seulement) et la fréquence sur une période explicite.
- [ ] Comparer des runs avant et après une amélioration du pipeline : taille des échantillons, état des caches, limites. Le passage des JDK en parallèle (TP 5) peut servir d'amélioration.

**Preuves :** tableau ou graphique, export des événements, script.

## À décider ensemble

- **Registre :** accessible par tous. Une image restée sur le PC de Hanane ne serait visible ni par Mouad ni par Soufian.
- **Jenkins de référence :** un seul pour les preuves finales, avec Docker et SonarQube.
- **Événements :** noter l'heure du commit, du build et du déploiement dès le premier build.

## Règles communes

- Un chantier = une branche (`feature/ch01-postgresql`) = une pull request relue par un autre membre.
- Aucun push direct sur `main` ; fusion seulement après un build vert.
- Livrer les tests avec le code : la Quality Gate a déjà bloqué du nouveau code non testé au TP 4.
- Prévenir l'équipe avant de modifier `Jenkinsfile`, `pom.xml` ou `Application.java` : plusieurs chantiers y touchent.
- Aucun mot de passe ni jeton dans Git.
- Faire la capture rouge **avant** de corriger.
- Chacun rédige la section de ses chantiers : modification, résultat attendu, preuve observée, interprétation.
- Légender chaque capture : numéro du chantier, numéro de build ou SHA, action réalisée, ce qu'elle prouve.
- Indiquer ce qui est exécuté réellement et ce qui est simulé.
