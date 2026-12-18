# Vérification du Jalon 5 — MariaDB et intégration

Branche feature/docker-integration, issue de 467de7d. Vérification les 18–19 décembre 2026 sur Windows. JDK 21.0.10 côté hôte, release Java 17, Maven Wrapper 3.9.16, Spring Boot 3.3.13, Hibernate 6.5.3.Final et Security 6.3.10.

## Suite H2 autonome

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

La première vérification du Jalon 5 et la vérification finale après les recettes natives et Docker donnent **BUILD SUCCESS** : 334 cas recensés, **262 cas réussis**, 72 cas ignorés (suites opt-in MariaDB désactivées), aucun échec ni erreur, et production du JAR. Le journal final est `.jalon5-verification.log` (1 min 01 s). Les tests paramétrés désactivés au niveau de leur classe ne sont comptabilisés qu'une fois par méthode dans le rapport de cette exécution. La suite MariaDB activée comptabilise leurs invocations séparément.

## Préparation MariaDB — Adam

Le poste possède MariaDB 10.11.16 dans XAMPP, à l'écoute sur 3306. Le serveur avait un SQL mode sans STRICT_TRANS_TABLES. Les profils local et docker ainsi que les connexions de test imposent un mode strict au niveau de la session JDBC, sans modifier la configuration globale du serveur ni les bases de TP.

Dans le client SQL d'administration, préparer la base distincte de test :

```sql
CREATE DATABASE gestion_stages_persistence_test CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE USER 'gestion_stages_test'@'localhost' IDENTIFIED BY '<mot-de-passe-prive>';
GRANT ALL PRIVILEGES ON gestion_stages_persistence_test.* TO 'gestion_stages_test'@'localhost';
```

Si la base ou le compte existe, vérifier le catalogue, la collation et les privilèges avant de réutiliser la base exclusivement dédiée aux tests destructifs. Ne pas utiliser un compte root ou des privilèges globaux. MariaDbTestSupport vérifie le produit, le catalogue, les droits, la collation et InnoDB avant de permettre à Hibernate de créer/recréer le schéma. La base est distincte de gestion_stages et gestion_stages_demo.

```powershell
$env:RUN_MARIADB_TESTS = "true"
$env:MARIADB_TEST_HOST = "127.0.0.1"
$env:MARIADB_TEST_PORT = "3306"
$env:MARIADB_TEST_USER = "gestion_stages_test"
$env:MARIADB_TEST_PASSWORD = (Get-Credential -UserName $env:MARIADB_TEST_USER -Message "MariaDB test").GetNetworkCredential().Password
.\mvnw.cmd --batch-mode --no-transfer-progress test "-Dtest=MariaDb*Test" "-Djunit.jupiter.execution.parallel.enabled=false"
```

Les variantes MariaDb héritent des scénarios H2 des tests de persistance, mapping, métier, concurrence, Security et provisioning. Les contextes natifs se ferment après chaque classe, le verrouillage utilise une attente bornée de cinq secondes. La variable d'activation est requise. Fermer le terminal après la recette, ou supprimer les variables de test de sa session avant de revenir aux tests ordinaires.

La première exécution native a réalisé 260 cas : 259 réussis et un échec d'assertion. Le serveur a bien rejeté un sujet de 201 caractères par erreur 1406, SQLSTATE 22001. Le pilote MariaDB a produit BadSqlGrammarException via le traducteur JDBC de Spring, alors que H2 produisait DataIntegrityViolationException. Le test contrôle désormais précisément SQLSTATE 22001, tout en conservant les autres assertions de contraintes. Les huit cas concurrents, le test natif auparavant ignoré, les 134 cas métier, les 65 cas d'authentification et les 15 cas de provisioning ont réussi dès cette exécution.

Après correction, la seconde exécution native complète du 19 décembre a donné **BUILD SUCCESS**, 260 cas réussis, aucun échec, erreur ou cas ignoré. Le journal local `.jalon5-mariadb-final.log` contient les résultats de chaque classe (durée 8 min 26 s).

| Suite native | Réussis |
|---|---:|
| MariaDbPersistenceTest (ancien test ignoré) | 1 |
| MariaDbRepositoryTest | 33 |
| MariaDbMapperTest | 4 |
| MariaDbMetierTest | 134 |
| MariaDbConcurrenceTest | 8 |
| MariaDbAuthentificationSecurityTest | 65 |
| MariaDbInitialisationSecurityTest | 15 |
| **Total** | **260** |

Les contraintes, requêtes, auteurs persistés, données accentuées, précision des dates, transactions et les huit scénarios de concurrence se comportent conformément aux assertions du contrat. Les suites réutilisent les vrais repositories et services. Les erreurs SQL volontairement provoquées par les tests de contraintes et d'unicité sont attendues.

## Recette native sur serveur HTTP réel

La base gestion_stages_demo, distincte de la base de test, a été créée en utf8mb4_bin avec un compte limité et des secrets générés localement. Le JAR a été démarré avec local,demo sur le port 18081, dont une première instance avec timeout de session d'une minute uniquement pour la recette.

Le runner de démonstration a créé ses données par StageMetierI après l'initialisation du premier ADMIN.

- Cinq comptes actifs (un administrateur, deux enseignants et deux étudiants), un seul administrateur.
- Trois stages affectés, deux en cours et un terminé, neuf étapes et cinq déclarations.
- Une réunion, une recommandation, un livrable et 21 événements.
- Statistiques total=3, planifies=0, enCours=2, termines=1, affectes=3, sansEncadrant=0.

Le script scripts/recette-http.py a effectué les connexions réelles des trois rôles, vérifié les redirections, le cookie HttpOnly/SameSite=Lax, le renouvellement d'identifiant de session, GET /api/session sans cache, les refus JSON 401/403, CSRF absent/ancien, logout avec CSRF et refus de logout par GET. L'expiration après 65 secondes sur l'instance à une minute a réussi.

Le redémarrage local,demo sans ADMIN_EMAIL, ADMIN_PASSWORD ni DEMO_PASSWORD a préservé le relevé des 11 tables et les empreintes de comptes. Les fichiers .jalon5-native-before.log et .jalon5-native-after.log sont identiques. Une nouvelle connexion de chaque rôle a réussi. Le timeout normal a été restauré à 30 minutes lors de cette seconde exécution.

## Recette Docker

Docker Engine 29.10.2 et Compose 5.8.1. L'image applicative a été construite par Dockerfile avec Maven Wrapper, JDK 17 et JRE Eclipse Temurin 17.0.21.1. Le service db utilise MariaDB 10.11.20 (image mariadb:10.11), en utf8mb4_bin. Les images de base ont été téléchargées et le build a réussi.

La recette a utilisé le projet Compose isolé `gestion-stages-jalon5-check`, port hôte 18080 et volume `gestion-stages-jalon5-check_mariadb_data`. La configuration `docker compose config --quiet` a réussi. La base n'a publié aucun port hôte.

Lors du premier démarrage sur volume vide, l'initialisation MariaDB a pris environ deux minutes et dépassé de quelques secondes la fenêtre de santé initiale. Le serveur est devenu healthy, mais Compose avait déjà interrompu le démarrage de app. La fenêtre a été ajustée à 60 secondes de période initiale et 30 tentatives de cinq secondes, puis le déploiement a réussi avec le volume initialisé conservé. L'administrateur applicatif a été créé sur le schéma neuf et sa connexion réelle a réussi.

| Vérification | Résultat observé |
|---|---|
| Démarrage avec profil docker | MariaDB healthy, app disponible, premier ADMIN authentifié |
| Initialisation explicite local,demo dans le même conteneur | 5 comptes, 3 stages, 21 événements et données de suivi |
| Connexion réelle des trois rôles | Réussie, mêmes vérifications HTTP que sur le serveur natif |
| Retour au profil docker | Relevé identique des 11 tables et statistiques |
| docker compose restart | Relevé identique, nouvelle connexion des trois rôles réussie |
| docker compose down puis up | Conteneurs recréés, volume et relevé identiques |
| Nouvelle recréation sans variables ADMIN_* ni DEMO_PASSWORD | Absence de valeurs de provisioning confirmée par inspection du conteneur, relevé identique, trois connexions réussies |
| Runtime | Java 17.0.21.1, MariaDB 10.11.20, port applicatif publié sur 127.0.0.1 |

Le relevé `scripts/recette-persistance.sql` porte sur IDs, états, versions, auteurs, dates, statistiques et empreintes des hashes. Les résultats `.jalon5-compose-before.log`, `.jalon5-compose-normal.log`, `.jalon5-compose-restart.log`, `.jalon5-compose-recreated.log` et `.jalon5-compose-no-admin.log` sont identiques. Les statistiques sont (3, 0, 2, 1, 3, 0), avec cinq comptes et 21 événements. Le volume est toujours présent après arrêt et suppression des conteneurs de recette. Aucun autre projet Docker n'a été modifié.

La configuration finale de santé a été vérifiée sur le volume initialisé et lors des recréations. La première initialisation sur volume vierge a été observée jusqu'à la disponibilité MariaDB avec la fenêtre précédente.

Les journaux de construction et démarrage sont `.jalon5-compose-build.log` et `.jalon5-compose-start.log`. Les variables générées pour la recette sont conservées dans des fichiers privés ignorés par Git ; aucune valeur secrète n'est publiée dans cette documentation.

## Relais vers les interfaces web

Les services métier, la persistance et l'authentification de base sont livrés. Les tests HTTP réels utilisent uniquement login, navigation, session et refus de sécurité. Les tests de routes métier de Security restent des sondes confinées aux sources de test.

Les guides de développement [Afra](../../guides/afra-ssr.md) et [Khaled](../../guides/khaled-rest-csr.md) détaillent les responsabilités, branches, services, tests et contrats. L'[installation locale](../../guides/installation-locale.md) permet de développer avec MariaDB native et Maven. Les pages métier, leurs contrôleurs et la recette complète SSR/CSR dans le navigateur attendent le Jalon 6.

## Compatibilité et limites

Le POM, les 30 fichiers Java partagés, les 11 entités, les 11 repositories, StageMetierImpl, les contrôleurs d'authentification et les trois contrats restent identiques au commit 467de7d. L'ordre de l'initialiseur ADMIN est explicite pour permettre l'initialiseur demo facultatif ensuite. Les connexions MariaDB imposent la validation stricte des longueurs et la suite native vérifie la base avant `create-drop`.

Le JAR final contient du bytecode 61 (Java 17), le pilote MariaDB et le profil docker, sans H2 ni classes de test. L'image Docker exécute le JAR comme utilisateur 10001:10001. La comparaison des fichiers modifiés et nouveaux avec les secrets générés n'a révélé aucune correspondance. Les paramètres privés `.env.*` sont ignorés par Git et exclus du contexte Docker. `git diff --check` ne signale aucune erreur.

La procédure d'installation a été réalisée sur le poste d'Adam avec son XAMPP existant. Les postes d'Afra et Khaled n'ont pas été utilisés. La cible de déploiement est locale (HTTP sur localhost), conformément à la recette académique. Le déploiement après intégration des interfaces métier sera vérifié avec la recette finale du projet.

Les changements restent disponibles pour revue sur feature/docker-integration. Aucun commit, push, merge ni développement du Jalon 6 effectué.
