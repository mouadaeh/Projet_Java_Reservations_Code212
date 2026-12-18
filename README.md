# Réservation de matériel · Code 212

Service Java 17 pour un catalogue de matériel et la réservation de créneaux. Le domaine gère les réservations, les conflits horaires et les annulations en mémoire. Le serveur HTTP de démonstration expose trois routes GET et écoute uniquement sur la machine locale. Les opérations métier de création et d’annulation sont couvertes par les tests et restent dans le service Java.

## Démarrage local

Avec un JDK 17+, Maven 3.9+ et accès à Maven Central ou au miroir de l’établissement pour le premier build :

```sh
mvn -B clean verify
java -jar target/reservations-1.0.0.jar 8080
```

Depuis un second terminal :

```sh
curl -fsS http://127.0.0.1:8080/health
curl -fsS http://127.0.0.1:8080/materiels
curl -fsS http://127.0.0.1:8080/reservations
```

La première commande renvoie `ok`. Le catalogue contient trois matériels et une réservation de démonstration apparaît dans la liste. Arrêtez le serveur avec Ctrl+C.

## Suivi des versions soumises

Le paquet `ma.uca.code212.soumissions` suit une version du commit au Product Label, en mémoire pour l'instant :

```text
VERIFYING -> TO_FIX
VERIFYING -> VERIFIED -> DEPLOYING -> READY -> Product Label
                         DEPLOYING -> DEPLOY_FAILED
```

Une soumission est liée à un SHA complet et au digest approuvé. `TO_FIX` et `DEPLOY_FAILED` sont définitifs : l'équipe soumet une nouvelle révision. La démonstration V1/V2 utilise des données fictives :

```sh
java -cp target/reservations-1.0.0.jar ma.uca.code212.soumissions.DemonstrationSoumissions
```

## Jenkins

Versionnez le contenu de cette archive à la racine d’un dépôt Git. Utilisez un agent Linux disposant de Git, du JDK 17+ et de Maven dans le PATH. Si plusieurs agents ont des configurations différentes, remplacez `agent any` par un bloc `agent { label 'LABEL_DU_LABO' }`. Créez un job Pipeline avec **Pipeline script from SCM**, sélectionnez Git et indiquez `Jenkinsfile` comme chemin du script. Le pipeline initial récupère les sources et lance Maven. Les TP indiquent les étapes à ajouter au fil des séances.
