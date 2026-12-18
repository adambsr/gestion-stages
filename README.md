# GestionStages — backend et authentification Stateful

Mini-projet IIT du cours Architectures logicielles évoluées — Framework Spring.
Jalons 1 à 3 fusionnés dans main. Jalon 4 réalisé sur `feature/spring-security` depuis le commit `41b36af`.

Le contrat V1 est approuvé selon la confirmation communiquée par Adam. Le socle fournit le démarrage Spring Boot, les dépendances, les packages et les déclarations métier communes. Le Jalon 2 ajoute 11 entités JPA, 11 repositories Spring Data et un mapper de lecture testé. Le Jalon 3 implémente les 41 opérations métier, leurs transactions, autorisations, validations et événements. Le Jalon 4 ajoute la connexion en base, la session commune SSR/CSR, CSRF, les restrictions de rôle, les refus JSON et l'initialisation sécurisée du premier administrateur. L'infrastructure native reste au Jalon 5 avant le démarrage des interfaces métier web.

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

## Lancement local ultérieur

Le profil `local` utilise `DB_HOST` (localhost par défaut), `DB_PORT` (3306), `DB_NAME` (gestion_stages), `DB_USER` et `DB_PASSWORD`. Voir l'[installation MariaDB native](docs/architecture.md#installation-locale), puis lancer `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`.

H2 possède une portée Maven `test` et ne fait pas partie du JAR applicatif. Le profil `test` décrit ici est chargé pendant les tests. La connexion, la navigation d'authentification et `GET /api/session` sont livrés ; les pages et endpoints métier restent au jalon web. Après connexion, la destination du rôle peut encore donner 404 tant que sa couche web n'existe pas.

Lors du premier lancement sur une base sans administrateur, fournir `ADMIN_EMAIL` et `ADMIN_PASSWORD` dans l'environnement avec les invites masquées de l'architecture. Le démarrage refuse des valeurs absentes ou invalides et ne remplace jamais un administrateur existant. Les tests désactivent cette initialisation par défaut et n'utilisent que des comptes fictifs isolés.

## Initializr et Wrapper

Le squelette a été téléchargé depuis [Spring Initializr](https://start.spring.io/) avec Maven, Java 17, Jar et les métadonnées `tn.iit:gestion-stages`. Son catalogue ne proposait plus Boot 3.3.13. La procédure de repli approuvée a été appliquée au squelette 4.2.1 minimal, puis le POM a été aligné sur les TP Boot 3.3.13 et le Wrapper sur Maven 3.9.16 avant compilation.

Le script Windows généré a reçu une correction ciblée pour accepter un répertoire Maven sans cible de lien symbolique. Aucun paramètre Maven propre au poste d'Adam n'est versionné.

## Vérification facultative MariaDB

La suite courante reste autonome sur H2. Adam peut préparer une base native distincte nommée `gestion_stages_persistence_test` et un utilisateur limité à cette base. Définir `MARIADB_TEST_HOST` (localhost par défaut), `MARIADB_TEST_PORT` (3306), `MARIADB_TEST_USER` et `MARIADB_TEST_PASSWORD`, puis activer explicitement la commande suivante.

```powershell
$env:RUN_MARIADB_TESTS = "true"
.\mvnw.cmd test "-Dtest=MariaDbPersistenceTest"
```

Ce profil de test utilise create-drop sur cette seule base dédiée. Désactiver la variable ou fermer le terminal après la vérification. Le contrôle natif reste reporté au Jalon 5 si cette base n'est pas disponible. Afra n'a aucune tâche Docker.
