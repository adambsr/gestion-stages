# Architecture et environnements V1

[Guide d'équipe](../Repartition_et_Contrat_SpringBoot.md) · [Métier](contrat-metier.md) · [SSR](contrat-ssr.md) · [REST et CSR](contrat-http.md)

**Responsable — Ahmed Adam Boussarsar.** Les Jalons 1 à 5 ont livré le socle, les 41 opérations métier, la persistance, la sécurité initiale et Docker. Le Jalon 6 a livré le SSR, puis la branche de parité a ajouté le REST/CSR et séparé l'[authentification par session SSR et JWT CSR](security.md). Les résultats historiques sont dans [Jalon 5](adam/tests/integration.md) ; la [recette Jalon 7](rapport/recette-jalon7.md) décrit la vérification intégrée.

## Choix issus des TP

Les chemins de référence partent de `TPs/` à côté du projet. Les sources des TP restent hors du dépôt.

| Référence | Décision pour le projet |
|---|---|
| `ioc-maven-spring-boot/src/main/java/dev/spring/maven/metier/ICandidatMetier.java` et `CandidatMetierAnnotationImpl.java` | Séparer contrat et implémentation Spring. Retenir le nom `StageMetierI` des notes et l'injection par constructeur des TP MVC avancés. |
| `jpa-spring-data-spring-boot/src/main/java/spring/jpa/repository/ProduitRepository.java` et les variantes `relations` | `JpaRepository`, requêtes dérivées, JPQL et associations explicites. Les profils distincts justifient une association simple avec le compte. |
| `jpa-springboot-Thymeleaf6/src/main/resources/templates/layout.html` et `jpa-springboot-Thymeleaf7/src/main/java/spring/jpa/controller/ProduitController.java` | Layout, formulaires, validation Jakarta et modèles nommés. Remplacer l'accès direct aux repositories par le contrat du cours. |
| `jpa-springboot-ServiceWeb-REST/src/main/java/spring/jpa/controller/ProduitRESTController.java`, `client-rest-java` et les deux clients PHP | Réutiliser les verbes et les échanges JSON. L'énoncé exige des DTO et laisse le client au choix. JavaScript avec `fetch` permet de tout héberger dans le JAR. |
| `jpa-spring-boot-ServiceWeb-REST-Security-Partie-01-Stateful` et `Partie-02-Stateless` | Deux chaînes Security : session et CSRF de formulaire pour SSR, JWT en cookie et CSRF lié au jeton pour CSR. Les deux réutilisent le compte BCrypt et les contrôles métier. |

Les POM de JPA et Thymeleaf 2–3 divergent des sept projets Thymeleaf 4–7, REST et Security. Ces sept projets convergent sur Java 17, Spring Boot 3.3.13, MariaDB et Maven 3.9.16. La version du cours est une cible académique à réévaluer avant exposition publique. Les rapports Surefire copiés entre TP ne constituent pas des résultats du projet.

## Socle à générer par Adam

- Initializr, Maven, Java, Jar, `tn.iit:gestion-stages:0.0.1-SNAPSHOT`, nom `GestionStages`, description « Gestion des stages et du suivi des étudiants », package `tn.iit.gestionstages`. Cible Java 17, Spring Boot 3.3.13 et plugin `spring-boot-maven-plugin`. JDK 21.0.10 observé chez Adam, compilation ciblée sur 17.
- Si Initializr ne propose plus ce parent, utiliser un squelette minimal stable puis aligner parent, starters, imports des tests et propriétés sur les TP Boot 3.3.13 avant compilation. Vérifier le POM à trois. Préserver les documents existants et éviter un second répertoire Maven imbriqué.
- Conserver `mvnw`, `mvnw.cmd` et `.mvn/wrapper/maven-wrapper.properties`. Wrapper 3.3.4, `distributionType=only-script`, Maven 3.9.16. Le premier lancement peut télécharger Maven et des dépendances, dont `spring-security-test` absent du cache observé.
- Starters `org.springframework.boot:spring-boot-starter-` avec les suffixes `web`, `data-jpa`, `thymeleaf`, `validation` et `security`. Ajouter `nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect:3.4.0` et `org.mariadb.jdbc:mariadb-java-client` en runtime pour le pilote. Portée test pour `spring-boot-starter-test`, `org.springframework.security:spring-security-test` et `com.h2database:h2`. Laisser le parent gérer les versions sauf le Layout Dialect.
- La parité CSR a ajouté `spring-security-oauth2-jose` pour signer et valider les JWT. Aucun besoin de CORS, XML, framework JS, DevTools, Lombok, MapStruct ou outil de migration. Toute autre évolution de ces choix passe par la revue du contrat.

## Découpage logique et physique

`Navigateur → MVC ou REST → StageMetierI → StageMetierImpl → repositories → JPA → MariaDB`. En SSR, MVC fournit le modèle que Thymeleaf transforme en HTML. En CSR, le navigateur charge une page statique, appelle `/api/**` et met à jour le DOM avec les données JSON issues du même service. Les deux adaptateurs partagent les référentiels administratifs, le détail, l'état, l'historique et les statistiques. Voir les [diagrammes UML](uml/README.md).

Trois tiers physiques — navigateur, serveur Spring Boot avec Tomcat embarqué sur le port 8080, MariaDB sur le port 3306 via JDBC. Ils peuvent cohabiter en local. Pour la démonstration, seuls l'application et le serveur de données sont conteneurisés. Le navigateur accède uniquement à l'application.

### Dossiers et propriétaires

Les packages Java partent de `src/main/java/tn/iit/gestionstages/` et leurs tests de `src/test/java/tn/iit/gestionstages/`. Les ressources partent de `src/main/resources/`.

| Responsable | Arborescence sur la branche de parité |
|---|---|
| Adam | `GestionStagesApplication.java`, `model/`, `repository/`, `metier/StageMetierI.java`, `metier/{dto,enums,exception,impl}/`, `security/`, `config/`, tests `{repository,metier,security,integration}/` |
| Afra | `web/ssr/` pour MVC, `auth/` pour la session, `form/` et `exception/` pour l’adaptation des formulaires. `templates/` contient la connexion, le layout, les fragments et les erreurs. `templates/admin/` classe les vues par rubrique. `messages.properties` fournit leurs libellés. |
| Khaled | `web/rest/admin/` pour l’administration, `suivi/` pour les stages des enseignants et étudiants, `auth/` pour le JWT et `session/` pour `GET /api/session`. `config/`, `dto/`, `mapper/` et `exception/` contiennent les réglages JSON et les adaptateurs communs aux routes REST. |
| Afra avec Khaled | `static/commun/css/` pour les styles partagés et Bootstrap local |
| Adam | POM, Wrapper, fichiers Git, `README.md`, `.env.example`, `.dockerignore`, `Dockerfile`, `compose.yaml`, `application.properties` et variantes `local` et `docker`, `src/test/resources/application{,-test}.properties` |
| Équipe | `AGENTS.md`, guide, contrats et architecture. Adam coordonne les modifications. La documentation backend et ses résultats sont regroupés dans `docs/adam/` et `docs/adam/tests/`. Chaque auteur documente ses résultats pour le rapport commun et ajoute ses figures dans `docs/uml/{ssr,rest-csr,metier-persistance}/`. Rapport commun sous `docs/rapport/`. |

`static/csr/` expose les trois pages d’entrée et les pages d’administration sous `admin/`. Les modules sous `js/auth/`, `js/admin/` et `js/suivi/` correspondent aux trois parcours. `js/api.js` centralise les requêtes et le CSRF, et `js/commun.js` fournit les composants DOM réutilisés. `css/suivi.css` complète le thème commun pour les pages enseignant et étudiant.

`src/test/java/` suit le découpage Java et `support/` contient les fixtures partagées. `src/test/js/` vérifie le client CSR et les références des pages. `src/test/resources/` contient les profils de test. Les tests de sécurité servent les mêmes pages CSR que l’application.

## Persistance

Chaque entité est une classe `@Entity` avec constructeur sans argument, `Long id` généré par `IDENTITY`. Stocker les énumérations en chaînes. Les noms et contraintes de champs suivent le [contrat métier](contrat-metier.md#types-publics). Les vues aplatissent les relations. Ne pas recopier les libellés dérivés dans toutes les tables.

| Entité | Champs persistants et associations |
|---|---|
| `Compte` | `email` unique normalisé, `motDePasseHash`, `role`, `actif`. Un compte a un profil unique correspondant à son rôle, aucun pour ADMIN. |
| `Etudiant` | `matricule` unique, `nom`, `prenom`, `classe`. Relation 1–1 obligatoire et unique vers `compte`. |
| `Enseignant` | `nom`, `prenom`, `specialite`. Même contrainte sur `compte`. |
| `Entreprise` | `raisonSociale`, `adresse`, `email`, `telephone`. Une entreprise accueille 0 à plusieurs stages. |
| `Stage` | `sujet`, `dateDebut`, `dateFin`, `etat`. Plusieurs stages successifs pour un `etudiant`, une seule `entreprise` par stage. Plusieurs stages pour un `enseignant`, facultatif uniquement avant le démarrage. |
| `EtapeProgression` | `stage`, `ordre`, `libelle`, `etat`, `validateur`, `declarationValidee` et `dateValidation`. Unicité du couple stage et ordre. Les trois derniers champs sont renseignés ensemble. |
| `DeclarationAvancement` | Chaque révision appartient à une `etape` et à un `etudiant`. `description` et `dateDeclaration`. Le stage se déduit de l'étape. |
| `ReunionSuivi` | `stage`, `enseignant` créateur, `dateHeure`, `objet`, `compteRendu`. |
| `Observation` | `stage`, `enseignant` auteur, `type`, `contenu`, `dateCreation`. |
| `Livrable` | `stage`, `etudiant` auteur, `titre`, `description`, `lien`, `dateDepot`. |
| `HistoriqueStage` | `stage`, `auteur` lié au compte, `evenement`, `dateEvenement`, `detail`, `ancienEtat`, `nouvelEtat`. Relation facultative `encadrantAffecte` vers l'enseignant désigné pour chaque `AFFECTATION` ou `REAFFECTATION`. Les événements antérieurs conservent ainsi les références nécessaires pour contrôler les suppressions. |

Chaque stage a exactement trois étapes et 0 à plusieurs réunions, observations et livrables. Il a une trace de création dès la première transaction. Chaque étape possède 0 à plusieurs déclarations et au plus une déclaration validée lui appartenant. Placer les clés étrangères du côté enfant avec `@ManyToOne` et utiliser `mappedBy` pour les collections inverses utiles. Éviter `CascadeType.REMOVE` sur les référentiels. Ne jamais propager la suppression d'un enfant au parent.

### Repositories et cohérence

Une interface par entité, `NomEntiteRepository extends JpaRepository<NomEntite, Long>`. Méthodes prévues en plus des opérations standard.

| Entité | Requêtes principales |
|---|---|
| Compte, Etudiant, Enseignant | `findByEmailIgnoreCase`, `existsByEmailIgnoreCase` sur Compte, `findByCompteId` sur les profils et `existsByMatricule` sur Etudiant |
| Entreprise | `findByRaisonSocialeContainingIgnoreCase` |
| Stage | `findByEtudiantId`, `findByEnseignantId`, `existsByEtudiantIdAndEtatNot`, `countByEtat`, `countByEnseignantIsNotNull` et contrôles des références utilisées |
| EtapeProgression | `findByStageIdOrderByOrdreAsc`, `findByIdAndStageId`, `countByStageIdAndEtat` |
| DeclarationAvancement | `findByEtapeIdOrderByIdDesc`, `findFirstByEtapeIdOrderByIdDesc`, `findByIdAndEtapeId` |
| ReunionSuivi | `findByStageIdOrderByDateHeureAscIdAsc`, `findByIdAndStageId` |
| Observation, Livrable | `findByStageIdOrderByDateCreationDescIdDesc` et `findByStageIdOrderByDateDepotDescIdDesc` respectivement |
| HistoriqueStage | `findByStageIdOrderByDateEvenementDescIdDesc` et vérification des références historiques |

Les lectures sont `@Transactional(readOnly = true)`, les mutations `@Transactional`. Désactiver `spring.jpa.open-in-view` et construire les DTO dans le service. Utiliser des requêtes dédiées avec `@Lock(PESSIMISTIC_WRITE)` pour sérialiser la création d'un stage par étudiant ainsi que les écritures concurrentes sur un stage. Pour un transfert d'étudiant en planification, protéger aussi la disponibilité du nouvel étudiant. Vérifier les conflits sous verrou et tester les contraintes sur MariaDB.

## Sécurité commune

Adam configure `SecurityFilterChain`, `@EnableMethodSecurity`, `@PreAuthorize`, `CompteUserDetailsService`, `ActeurCourant`, `BCryptPasswordEncoder` et `RoleAuthenticationSuccessHandler`. Traduire les rôles en autorités `ROLE_ADMIN`, `ROLE_ENSEIGNANT`, `ROLE_ETUDIANT`.

Le Jalon 4 réutilise `ComptePrincipal`, `ActeurCourant` et le bean BCrypt du Jalon 3. Il ajoute `CompteUserDetailsService`, le fournisseur DAO, une chaîne de filtres, la connexion par rôle, CSRF et les refus adaptés à SSR/REST. Un filtre relit le compte avant CSRF et invalide les sessions devenues indisponibles. Les contrôles métier restent inchangés. La [documentation Security](security.md) fixe le relais vers les couches web et les seuls éléments d'authentification déjà livrés.

- Public pour `/login` et ses seuls assets nécessaires. Session requise pour le reste. Restreindre `/admin/**` à ADMIN, chaque page CSR à son rôle, les assets CSR aux comptes connectés, `/api/session` à tous les comptes actifs et `/api/stages/**` aux deux rôles de suivi.
- Vérifier dans le métier le compte actif et les droits sur le stage et ses enfants. Une ancienne session ne donne aucun droit après réaffectation.
- Formulaire commun et CSRF actif, sans deuxième login REST. Adam traite les refus en amont de MVC conformément au [format HTTP](contrat-http.md#contrat-des-erreurs). Ne jamais écrire un mot de passe, un jeton ou le corps d'un formulaire de connexion dans les logs.
- Initialiser le premier administrateur seulement s'il manque, à partir de `ADMIN_EMAIL` et `ADMIN_PASSWORD`. Refuser une initialisation sans valeurs valides, sans remplacer de mot de passe existant. En test, utiliser exclusivement des données fictives isolées.

## Installation locale

**Parcours d'Afra et des autres membres, sans Docker.** Le [guide d'installation](guides/installation-locale.md) détaille l'installation de MariaDB 10.11 ou l'usage de XAMPP, les commandes Maven, les identifiants de base et les données facultatives de développement. Les tests H2 nécessitent uniquement Java et le Wrapper. Apache et PHP sont inutiles.

Avec un compte d'administration MariaDB local, sur une installation neuve, remplacer le mot de passe d'exemple par une valeur privée dans le client SQL. Si la base ou l'utilisateur existe déjà, vérifier ses droits et conserver les données.

```sql
CREATE DATABASE IF NOT EXISTS gestion_stages CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE USER IF NOT EXISTS 'gestion_stages_app'@'localhost'
    IDENTIFIED BY '<mot-de-passe-local>';
GRANT ALL PRIVILEGES ON gestion_stages.* TO 'gestion_stages_app'@'localhost';
```

Depuis `GestionStages/` dans PowerShell, définir les variables pour la session de lancement. Le client SQL et l'application doivent utiliser le même mot de passe MariaDB. Les invites masquent la saisie.

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd test
$env:DB_HOST = "localhost"
$env:DB_PORT = "3306"
$env:DB_NAME = "gestion_stages"
$env:DB_USER = "gestion_stages_app"
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USER -Message "MariaDB locale").GetNetworkCredential().Password
$env:ADMIN_EMAIL = "admin@example.test"
$env:ADMIN_PASSWORD = (Get-Credential -UserName $env:ADMIN_EMAIL -Message "Administrateur initial").GetNetworkCredential().Password
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Ouvrir `http://localhost:8080/login`. Le backend authentifie et redirige selon le rôle ; les destinations métier peuvent encore donner 404 avant livraison des pages. Arrêter avec Ctrl+C. Fermer le terminal pour libérer ces variables. Le Wrapper ne charge pas automatiquement `.env`. Les futurs tests SSR/REST restent autonomes sur H2.

| Profil | Base et configuration |
|---|---|
| `local` | URL `jdbc:mariadb://` suivie de `DB_HOST:DB_PORT/DB_NAME`, utilisateur `DB_USER` et mot de passe `DB_PASSWORD`. Hibernate `ddl-auto=update`. |
| `test` | `src/test/resources/application.properties` active `test`. H2 en mémoire `jdbc:h2:mem:gestion_stages;DB_CLOSE_DELAY=-1`, pilote H2 et `create-drop`. Aucun secret ni service externe. |
| `docker` | MariaDB interne `db:3306/gestion_stages` par défaut. Même pilote, variables et stratégie `update` que le profil local. |
| `local,demo` | Initialisation facultative après l'administrateur, sur la seule base `gestion_stages_demo`, mot de passe des profils fourni par `DEMO_PASSWORD`. |
| `test,mariadb-test` | Base dédiée `gestion_stages_persistence_test`, contrôlée avant `create-drop`. Activation explicite par `RUN_MARIADB_TESTS=true` et variables `MARIADB_TEST_*`. |

Rendre les paramètres communs disponibles aussi en test, en particulier `open-in-view=false`. Les paramètres de base et secrets des profils réels ne doivent pas être requis en test. Aucun écrasement automatique des bases des TP. Adam documente et sauvegarde les données avant toute évolution destructive du schéma.

## Déploiement et vérification par Adam uniquement

Construction multi-stage avec Wrapper et JDK 17, exécution JRE 17. Service `app`, profil `docker`, port 8080 publié sur localhost. Service `db`, image `mariadb:10.11`, port 3306 uniquement interne, contrôle de disponibilité avant démarrage de l'application. Volume `mariadb_data` monté sur `/var/lib/mysql`. Voir la [procédure Docker](adam/deploiement.md) et le [diagramme physique](uml/metier-persistance/deploiement.mmd).

```powershell
docker compose config --quiet
docker compose up --build -d
docker compose ps
docker compose logs app
```

Au Jalon 5, vérifier les trois rôles sur le login/session et les données fictives via les services. La recette complète à trois rôles dans les pages métier intervient après leur livraison. Noter les identifiants conservés, puis exécuter les commandes suivantes.

```powershell
docker compose down
docker compose up -d
docker compose ps
```

Se reconnecter et comparer les mêmes comptes, étapes, affectations, statistiques et historiques. Conserver le volume. Consigner les résultats réellement observés et les éventuelles corrections dans la documentation d'intégration.
