# GestionStages — backend, authentification Stateful et intégration

Mini-projet IIT du cours Architectures logicielles évoluées — Framework Spring.
Jalons 1 à 4 fusionnés dans main. Jalon 5 sur `feature/docker-integration` depuis le commit `467de7d`.

Le contrat V1 est approuvé selon la confirmation communiquée par Adam. Les 11 entités, 11 repositories, les 41 opérations métier et l'authentification Stateful sont livrés. Le Jalon 5 ajoute la recette MariaDB native, Docker Compose, les données de développement facultatives et les guides de prise en main. Le login, la navigation d'authentification et GET /api/session existent déjà. Les interfaces métier SSR et REST/CSR sont à réaliser au Jalon 6.

## Guides de prise en main

- [Installation MariaDB locale et données fictives](docs/guides/installation-locale.md), parcours commun sans Docker.
- [Afra — développement SSR](docs/guides/afra-ssr.md).
- [Khaled — développement REST/CSR](docs/guides/khaled-rest-csr.md).
- [Adam — déploiement Docker](docs/deploiement.md) et [résultats d'intégration](docs/tests/integration.md).

## Compiler et tester sans Docker

Installer un JDK 17 ou 21. Le premier lancement nécessite un accès Internet pour récupérer Maven et les dépendances. Le Wrapper remplace une installation Maven globale. Depuis ce dossier, dans PowerShell, exécuter les commandes suivantes.

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

Sous Linux ou macOS, utiliser `./mvnw`. Si le droit d'exécution manque dans une copie d'archive, utiliser `sh ./mvnw clean verify`.

Les tests activent automatiquement `test` avec H2 en mémoire. Afra peut compiler et tester sans serveur MariaDB, conteneur, identifiant local ni variable d'environnement. Java cible 17, Spring Boot 3.3.13 et Maven 3.9.16 sont alignés sur les TP. Le parent Boot gère les versions des dépendances, sauf le Layout Dialect 3.4.0.

## Contenu livré

- Classe `GestionStagesApplication` et configuration commune avec `open-in-view=false`.
- Interface `StageMetierI` avec ses 41 opérations, 20 records DTO, 5 enums et 4 exceptions métier.
- Packages réservés aux couches suivantes avec documentation de package et dossiers de ressources conservés par `.gitkeep`.
- Profil local MariaDB et configuration H2 réservée aux tests.
- Test du contexte Spring et de la connexion H2, tests des contraintes, relations, requêtes, mapping et rollback.
- Documentation du [modèle persistant](docs/persistance.md) et des [résultats du Jalon 2](docs/tests/persistance.md).
- Service `StageMetierImpl`, identité stable `ComptePrincipal`/`ActeurCourant` et encodeur BCrypt ; [fonctionnement métier](docs/metier.md) et [résultats du Jalon 3](docs/tests/metier.md).
- Authentification Stateful et interface minimale de connexion/session ; [fonctionnement et coordination Afra/Khaled](docs/security.md) et [résultats du Jalon 4](docs/tests/security.md).

Les [contrats](Repartition_et_Contrat_SpringBoot.md) et [AGENTS.md](AGENTS.md) fixent les responsabilités. Voir les [résultats et la provenance du socle](docs/tests/socle.md).

## Lancement local

Le profil `local` utilise `DB_HOST` (localhost par défaut), `DB_PORT` (3306), `DB_NAME` (gestion_stages), `DB_USER` et `DB_PASSWORD`. Suivre le [guide d'installation](docs/guides/installation-locale.md), puis lancer `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`. Le profil facultatif `local,demo` initialise exclusivement la base dédiée `gestion_stages_demo` via les services métier, à partir de `DEMO_PASSWORD` fourni localement.

H2 possède une portée Maven `test` et ne fait pas partie du JAR applicatif. Le profil `test` décrit ici est chargé pendant les tests. La connexion, la navigation d'authentification et `GET /api/session` sont livrés ; les pages et endpoints métier restent au jalon web. Après connexion, la destination du rôle peut encore donner 404 tant que sa couche web n'existe pas.

Lors du premier lancement sur une base sans administrateur, fournir `ADMIN_EMAIL` et `ADMIN_PASSWORD` dans l'environnement avec les invites masquées de l'architecture. Le démarrage refuse des valeurs absentes ou invalides et ne remplace jamais un administrateur existant. Les tests désactivent cette initialisation par défaut et n'utilisent que des comptes fictifs isolés.

## Initializr et Wrapper

Le squelette a été téléchargé depuis [Spring Initializr](https://start.spring.io/) avec Maven, Java 17, Jar et les métadonnées `tn.iit:gestion-stages`. Son catalogue ne proposait plus Boot 3.3.13. La procédure de repli approuvée a été appliquée au squelette 4.2.1 minimal, puis le POM a été aligné sur les TP Boot 3.3.13 et le Wrapper sur Maven 3.9.16 avant compilation.

Le script Windows généré a reçu une correction ciblée pour accepter un répertoire Maven sans cible de lien symbolique. Aucun paramètre Maven propre au poste d'Adam n'est versionné.

## Vérification facultative MariaDB

La suite courante reste autonome sur H2. Adam prépare une base native distincte nommée `gestion_stages_persistence_test` en utf8mb4_bin et un utilisateur limité à cette base (voir [la procédure](docs/tests/integration.md)). Définir `MARIADB_TEST_HOST` (localhost par défaut), `MARIADB_TEST_PORT` (3306), `MARIADB_TEST_USER` et `MARIADB_TEST_PASSWORD`, puis activer explicitement la commande suivante.

```powershell
$env:RUN_MARIADB_TESTS = "true"
.\mvnw.cmd test "-Dtest=MariaDb*Test" "-Djunit.jupiter.execution.parallel.enabled=false"
```

Ce profil utilise create-drop uniquement après vérification de la base dédiée et des privilèges du compte. Désactiver la variable ou fermer le terminal après la vérification. Afra et Khaled utilisent par défaut la suite H2 et MariaDB native pour leur lancement local. Adam assure les tâches Docker.
