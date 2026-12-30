# GestionStages — livraison SSR et REST/CSR (Jalon 7)

Mini-projet IIT du cours Architectures logicielles évoluées — Framework Spring.
L'application Spring Boot sert l'administration Thymeleaf (SSR), l'administration et le suivi en HTML/JavaScript (CSR), une API REST et une base MariaDB commune. Adam coordonne l'intégration ; Afra a livré le SSR et Khaled le REST/CSR. Le [dossier de recette Jalon 7](docs/rapport/recette-jalon7.md) distingue les résultats vérifiés des contrôles restants.

Le backend commun contient 41 opérations métier. L'administration SSR utilise une session et CSRF de formulaire ; le CSR utilise un JWT de 15 minutes en cookie `HttpOnly`, un CSRF distinct et une table de révocation. Les propositions JWT/parité ont été implémentées sur `feature/csr-admin-parity` ; leur validation formelle à trois reste nécessaire avant fusion.

Entrées : `/login` pour l'administration SSR ; `/csr/connexion.html` pour l'administration, l'enseignant et l'étudiant CSR. Les deux interfaces utilisent `StageMetierI` et les mêmes données. Voir le [contrat de parité](docs/khaled/contrat-parite-ssr-csr.md) et le [guide d'installation](docs/guides/installation-locale.md).

## Documentation de la livraison

Documents à lire avant de développer : les consignes du dépôt, le guide d'équipe, l'architecture, la sécurité commune, le contrat métier et le contrat de son interface. Les guides de prise en main détaillent les étapes de développement sur chaque branche.

- [AGENTS.md](AGENTS.md) et [guide de répartition et de validation](Repartition_et_Contrat_SpringBoot.md).
- [Architecture commune](docs/architecture.md), [sécurité SSR/CSR](docs/security.md) et [UML](docs/uml/README.md).
- [Installation MariaDB locale et données fictives](docs/guides/installation-locale.md), parcours commun sans Docker.
- [Afra — développement SSR](docs/guides/afra-ssr.md) et [contrat SSR](docs/contrat-ssr.md), branche `feature/ssr`.
- [Khaled — développement REST/CSR](docs/guides/khaled-rest-csr.md) et [contrat HTTP/CSR](docs/contrat-http.md), branche `feature/rest-csr`.
- [Contrat métier commun](docs/contrat-metier.md).
- [Recette et conformité](docs/rapport/recette-jalon7.md) ; [rapport S1 2026–2027](docs/rapport/rapport.md).

## Compiler et tester sans Docker

Installer un JDK 17 ou 21. Le premier lancement nécessite un accès Internet pour récupérer Maven et les dépendances. Le Wrapper remplace une installation Maven globale. Depuis ce dossier, dans PowerShell, exécuter les commandes suivantes.

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd clean verify
node --test src/test/js/csr-api.test.mjs
```

Sous Linux ou macOS, utiliser `./mvnw`. Si le droit d'exécution manque dans une copie d'archive, utiliser `sh ./mvnw clean verify`.

Les tests activent automatiquement `test` avec H2 en mémoire. Afra et Khaled peuvent compiler et tester sans serveur MariaDB, conteneur, identifiant local ni variable d'environnement. Java cible 17, Spring Boot 3.3.13 et Maven 3.9.16 sont alignés sur les TP. Le parent Boot gère les versions des dépendances, sauf le Layout Dialect 3.4.0.

## Backend livré par Adam

Le dossier [docs/adam](docs/adam/) regroupe la documentation technique et les preuves de vérification des jalons backend achevés. Ces documents servent de référence pour la maintenance, le rapport et l'intégration.

- Classe `GestionStagesApplication` et configuration commune avec `open-in-view=false`.
- Interface `StageMetierI` avec ses 41 opérations, 20 records DTO, 5 enums et 4 exceptions métier.
- Adaptateurs MVC et REST, DTO HTTP et pages pour les trois rôles.
- Profil local MariaDB et configuration H2 réservée aux tests.
- Test du contexte Spring et de la connexion H2, tests des contraintes, relations, requêtes, mapping et rollback.
- Documentation du [modèle persistant](docs/adam/persistance.md) et des [résultats du Jalon 2](docs/adam/tests/persistance.md).
- Service `StageMetierImpl`, identité stable `ComptePrincipal`/`ActeurCourant` et encodeur BCrypt ; [fonctionnement métier](docs/adam/metier.md) et [résultats du Jalon 3](docs/adam/tests/metier.md).
- Authentification par session SSR et JWT CSR ; [fonctionnement](docs/security.md) et [résultats historiques du Jalon 4](docs/adam/tests/security.md).
- [Déploiement Docker](docs/adam/deploiement.md) et [résultats d'intégration du Jalon 5](docs/adam/tests/integration.md).

Voir aussi les [résultats et la provenance du socle](docs/adam/tests/socle.md).

## Lancement local

Le profil `local` utilise `DB_HOST` (localhost par défaut), `DB_PORT` (3306), `DB_NAME` (gestion_stages), `DB_USER`, `DB_PASSWORD` et `GESTION_STAGES_CSR_CLE` (au moins 32 octets encodés en Base64). Suivre le [guide d'installation](docs/guides/installation-locale.md). Le mode HTTP de démonstration doit écouter uniquement sur `127.0.0.1` avec `--gestion-stages.csr.http-local=true`. Le profil facultatif `local,demo` initialise exclusivement `gestion_stages_demo` avec `DEMO_PASSWORD` fourni localement.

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
