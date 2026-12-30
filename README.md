# GestionStages — développement SSR et REST/CSR (Jalon 6)

Mini-projet IIT du cours Architectures logicielles évoluées — Framework Spring.
Les Jalons 0 à 5 sont terminés, vérifiés et intégrés à `main`. Le Jalon 6 est explicitement autorisé pour Afra Kout sur `feature/ssr` et Khaled Cherif sur `feature/rest-csr`.

Le contrat V1 est approuvé. Adam a terminé le développement initial du backend : socle Maven, 11 entités, 11 repositories, 41 opérations métier, authentification Stateful, recette MariaDB native, Docker Compose et données de développement facultatives. Les vérifications du Jalon 5 ont validé 262 cas sur H2 et 260 sur MariaDB native, ainsi que la persistance après redémarrage des conteneurs. Adam reste responsable du backend, de l'intégration commune et du déploiement Docker.

Afra et Khaled peuvent développer indépendamment leurs interfaces métier à partir du même commit de `main` validé, en utilisant les services réels de `StageMetierI` et, si nécessaire, le jeu de données facultatif `local,demo`. Le login, la navigation d'authentification et `GET /api/session` sont déjà disponibles.

Sur la branche locale `feature/csr-admin-parity`, l’administration est accessible en Thymeleaf à `/login` et en HTML/CSS/JavaScript à `/csr/connexion.html`. Les deux interfaces utilisent le même métier. Le CSR comprend aussi le suivi enseignant et étudiant. Voir le [contrat de parité](docs/khaled/contrat-parite-ssr-csr.md) et le [guide d’installation](docs/guides/installation-locale.md) pour configurer la clé JWT.

## Documentation de travail du Jalon 6

Documents à lire avant de développer : les consignes du dépôt, le guide d'équipe, l'architecture, la sécurité commune, le contrat métier et le contrat de son interface. Les guides de prise en main détaillent les étapes de développement sur chaque branche.

- [AGENTS.md](AGENTS.md) et [guide de répartition et de validation](Repartition_et_Contrat_SpringBoot.md).
- [Architecture commune](docs/architecture.md) et [authentification Stateful](docs/security.md).
- [Installation MariaDB locale et données fictives](docs/guides/installation-locale.md), parcours commun sans Docker.
- [Afra — développement SSR](docs/guides/afra-ssr.md) et [contrat SSR](docs/contrat-ssr.md), branche `feature/ssr`.
- [Khaled — développement REST/CSR](docs/guides/khaled-rest-csr.md) et [contrat HTTP/CSR](docs/contrat-http.md), branche `feature/rest-csr`.
- [Contrat métier commun](docs/contrat-metier.md).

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

Les tests activent automatiquement `test` avec H2 en mémoire. Afra et Khaled peuvent compiler et tester sans serveur MariaDB, conteneur, identifiant local ni variable d'environnement. Java cible 17, Spring Boot 3.3.13 et Maven 3.9.16 sont alignés sur les TP. Le parent Boot gère les versions des dépendances, sauf le Layout Dialect 3.4.0.

## Backend livré par Adam

Le dossier [docs/adam](docs/adam/) regroupe la documentation technique et les preuves de vérification des jalons backend achevés. Ces documents servent de référence pour la maintenance, le rapport et l'intégration.

- Classe `GestionStagesApplication` et configuration commune avec `open-in-view=false`.
- Interface `StageMetierI` avec ses 41 opérations, 20 records DTO, 5 enums et 4 exceptions métier.
- Packages réservés aux couches suivantes avec documentation de package et dossiers de ressources conservés par `.gitkeep`.
- Profil local MariaDB et configuration H2 réservée aux tests.
- Test du contexte Spring et de la connexion H2, tests des contraintes, relations, requêtes, mapping et rollback.
- Documentation du [modèle persistant](docs/adam/persistance.md) et des [résultats du Jalon 2](docs/adam/tests/persistance.md).
- Service `StageMetierImpl`, identité stable `ComptePrincipal`/`ActeurCourant` et encodeur BCrypt ; [fonctionnement métier](docs/adam/metier.md) et [résultats du Jalon 3](docs/adam/tests/metier.md).
- Authentification Stateful et interface minimale de connexion/session ; [fonctionnement et coordination Afra/Khaled](docs/security.md) et [résultats du Jalon 4](docs/adam/tests/security.md).
- [Déploiement Docker](docs/adam/deploiement.md) et [résultats d'intégration du Jalon 5](docs/adam/tests/integration.md).

Voir aussi les [résultats et la provenance du socle](docs/adam/tests/socle.md).

## Lancement local

Le profil `local` utilise `DB_HOST` (localhost par défaut), `DB_PORT` (3306), `DB_NAME` (gestion_stages), `DB_USER` et `DB_PASSWORD`. Suivre le [guide d'installation](docs/guides/installation-locale.md), puis lancer `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`. Le profil facultatif `local,demo` initialise exclusivement la base dédiée `gestion_stages_demo` via les services métier, à partir de `DEMO_PASSWORD` fourni localement.

H2 possède une portée Maven `test` et ne fait pas partie du JAR applicatif. Le profil `test` décrit ici est chargé pendant les tests. Le guide d’installation précise les paramètres de lancement HTTP réservés à la boucle locale.

Lors du premier lancement sur une base sans administrateur, fournir `ADMIN_EMAIL` et `ADMIN_PASSWORD` dans l'environnement avec les invites masquées de l'architecture. Le démarrage refuse des valeurs absentes ou invalides et ne remplace jamais un administrateur existant. Les tests désactivent cette initialisation par défaut et n'utilisent que des comptes fictifs isolés.

## Initializr et Wrapper

Le squelette a été téléchargé depuis [Spring Initializr](https://start.spring.io/) avec Maven, Java 17, Jar et les métadonnées `tn.iit:gestion-stages`. Son catalogue ne proposait plus Boot 3.3.13. La procédure de repli approuvée a été appliquée au squelette 4.2.1 minimal, puis le POM a été aligné sur les TP Boot 3.3.13 et le Wrapper sur Maven 3.9.16 avant compilation.

Le script Windows généré a reçu une correction ciblée pour accepter un répertoire Maven sans cible de lien symbolique. Aucun paramètre Maven propre au poste d'Adam n'est versionné.

## Vérification facultative MariaDB

La suite courante reste autonome sur H2. Adam prépare une base native distincte nommée `gestion_stages_persistence_test` en utf8mb4_bin et un utilisateur limité à cette base (voir [la procédure](docs/adam/tests/integration.md)). Définir `MARIADB_TEST_HOST` (localhost par défaut), `MARIADB_TEST_PORT` (3306), `MARIADB_TEST_USER` et `MARIADB_TEST_PASSWORD`, puis activer explicitement la commande suivante.

```powershell
$env:RUN_MARIADB_TESTS = "true"
.\mvnw.cmd test "-Dtest=MariaDb*Test" "-Djunit.jupiter.execution.parallel.enabled=false"
```

Ce profil utilise create-drop uniquement après vérification de la base dédiée et des privilèges du compte. Désactiver la variable ou fermer le terminal après la vérification. Afra et Khaled utilisent par défaut la suite H2 et MariaDB native pour leur lancement local. Adam assure les tâches Docker.
