# Persistance du Jalon 2

Le modèle et les repositories appartiennent à Adam. Les [contrats métier](../contrat-metier.md), [HTTP](../contrat-http.md) et [SSR](../contrat-ssr.md) conservent leurs signatures et leurs types. Les classes persistent les données nécessaires aux futurs services réels.

## Modèle et contraintes

Chaque classe de `tn.iit.gestionstages.model` possède un identifiant `Long` avec `GenerationType.IDENTITY`, un constructeur sans argument et des accesseurs explicites. Les enums sont stockées avec `EnumType.STRING`. Les annotations Jakarta de validation portent les bornes des champs simples. Les colonnes obligatoires et clés étrangères sont non nulles, sauf les références facultatives indiquées ci-dessous.

| Table et classe | Champs propres |
|---|---|
| `compte`, `Compte` | E-mail valide et unique de 150 caractères maximum, hash obligatoire jusqu'à 255 caractères, rôle et activation |
| `etudiant`, `Etudiant` | Matricule unique de 1–30 caractères, nom et prénom de 1–80 chacun, classe de 1–50 |
| `enseignant`, `Enseignant` | Nom et prénom de 1–80 chacun, spécialité de 1–100 |
| `entreprise`, `Entreprise` | Raison sociale de 1–150, adresse facultative jusqu'à 250, e-mail facultatif valide jusqu'à 150, téléphone facultatif jusqu'à 30 |
| `stage`, `Stage` | Sujet de 3–200, dates `LocalDate` obligatoires et état |
| `etape_progression`, `EtapeProgression` | Ordre de 1–3, libellé de 1–100, état, date de validation facultative en `Instant` |
| `declaration_avancement`, `DeclarationAvancement` | Description de 1–4 000 et date de déclaration en `Instant` |
| `reunion_suivi`, `ReunionSuivi` | Date et heure en `LocalDateTime`, objet de 1–150, compte rendu facultatif jusqu'à 4 000 |
| `observation`, `Observation` | Type, contenu de 1–4 000 et date de création en `Instant` |
| `livrable`, `Livrable` | Titre de 1–150, description facultative jusqu'à 4 000, lien facultatif jusqu'à 2 048, date de dépôt en `Instant` |
| `historique_stage`, `HistoriqueStage` | Événement, horodatage `Instant`, détail de 1–1 000, ancien et nouvel état facultatifs |

Les contraintes uniques nommées couvrent l'e-mail, le matricule et le couple stage/ordre. Les clés étrangères des relations 1–1 sont également uniques. Les index explicites concernent les stages par étudiant ou enseignant et les listes de suivi par parent et date ou identifiant.

Aucun mot de passe en clair n'est prévu. La normalisation de l'e-mail et le hachage seront réalisés par le métier et Security. Les fixtures de test contiennent un hash fictif destiné uniquement au stockage, sans prétendre tester l'authentification.

## Associations et responsabilités JPA

Les références suivantes sont les côtés propriétaires, porteurs des clés étrangères. Elles sont chargées en LAZY.

| Référence | Relation |
|---|---|
| Étudiant → compte et enseignant → compte | 1–1 obligatoire et unique dans chaque table de profil |
| Stage → étudiant et entreprise | N–1 obligatoire |
| Stage → enseignant courant | N–1 facultative avant le démarrage |
| Étape → stage | N–1 obligatoire |
| Déclaration → étape et étudiant auteur | N–1 obligatoire |
| Étape → déclaration validée | 1–1 facultative et unique |
| Étape → enseignant validateur | N–1 facultative |
| Réunion → stage et enseignant créateur | N–1 obligatoire |
| Observation → stage et enseignant auteur | N–1 obligatoire |
| Livrable → stage et étudiant auteur | N–1 obligatoire |
| Historique → stage et compte auteur | N–1 obligatoire |
| Historique → encadrant affecté | N–1 facultative, conserve les anciennes affectations |

Les deux collections inverses sont `Stage.etapes`, avec `mappedBy="stage"` et tri par ordre, et `EtapeProgression.declarations`, avec `mappedBy="etape"` et tri par identifiant décroissant. Les méthodes `ajouterEtape` et `ajouterDeclaration` synchronisent les deux côtés en mémoire. Leur usage ne persiste pas automatiquement les enfants.

Le [diagramme de classes](../uml/metier-persistance/classes-persistance.mmd) représente ces liens. La référence nullable à la déclaration validée évite d'exiger une déclaration lors de la création d'une étape. Les déclarations sont d'abord enregistrées, puis la version validée peut être référencée explicitement.

Aucune association ne déclare de cascade ou de suppression d'orphelin. Une suppression de réunion conserve son stage et son créateur. La suppression explicite d'une planification vide retire d'abord son historique et ses étapes, puis le stage. La décision d'autoriser cette opération sera prise dans la transaction métier.

## Repositories

Chaque interface de `repository` hérite de `JpaRepository<Entite, Long>`. Les sources de chaque interface constituent la liste exacte de ses signatures internes. Aucun DAO intermédiaire n'est ajouté.

| Repository | Utilité des méthodes spécifiques |
|---|---|
| `CompteRepository` | Recherche et existence d'un e-mail sans distinction de casse, exclusion d'un compte lors d'une modification |
| `EtudiantRepository` | Profil par compte, unicité du matricule, liste triée et recherche verrouillée |
| `EnseignantRepository` | Profil par compte et liste triée |
| `EntrepriseRepository` | Liste par raison sociale et recherche partielle sans distinction de casse |
| `StageRepository` | Listes globales, personnelles ou affectées, existence des références, états non terminés, comptages et recherche verrouillée |
| `EtapeProgressionRepository` | Ordre, appartenance au stage, comptages et existence d'un validateur |
| `DeclarationAvancementRepository` | Versions décroissantes, dernière version, appartenance à l'étape et références à l'étudiant |
| `ReunionSuiviRepository` | Réunions par stage, appartenance et créateur référencé |
| `ObservationRepository` | Observations par stage et auteur référencé |
| `LivrableRepository` | Livrables par stage et étudiant référencé |
| `HistoriqueStageRepository` | Historique par stage, compte auteur et encadrant précédemment affecté |

Les listes de stages placent les stages non terminés en premier, puis trient par date de début et identifiant décroissants. Les requêtes JPQL chargent étudiant et entreprise, avec une jointure externe sur l'encadrant pour conserver les stages non affectés. Les listes de suivi utilisent les dates puis les identifiants pour départager les égalités. Les réunions sont croissantes, les observations, livrables et historiques décroissants.

Les méthodes `chercherPourMiseAJour(Long id)` des repositories étudiant et stage portent `@Lock(PESSIMISTIC_WRITE)`. L'appelant doit ouvrir une transaction. Les futures garanties de concurrence porteront sur toute la transaction métier, et pas seulement sur une méthode de repository.

## Correspondance avec les DTO existants

`metier.impl.MetierMapper` est un composant de lecture sans repository, écriture ni règle d'autorisation.

| Entité | Résultat et éléments dérivés |
|---|---|
| Compte | `CompteVue`, sans hash |
| Étudiant et enseignant | Vue du profil, e-mail et activation depuis le compte associé |
| Entreprise | `EntrepriseVue`, champs directs |
| Stage | `StageVue`, références aplaties et encadrant nullable. Les deux nombres d'étapes sont fournis en arguments |
| Étape | `EtapeVue`, identifiants de validation et dernier identifiant de déclaration fourni en argument |
| Déclaration | `DeclarationVue`, stage déduit de l'étape |
| Réunion et observation | Vue avec prénom/nom du créateur historique, indépendamment de l'encadrant courant |
| Livrable | `LivrableVue`, valeurs facultatives conservées |
| Historique | `HistoriqueVue`, rôle depuis le compte auteur et libellé d'auteur fourni en argument |

Le mapping se fait pendant la transaction de lecture. Le DTO produit contient uniquement les valeurs du contrat et peut être lu après fermeture de cette transaction. `StatistiquesStages` sera construit depuis les comptages par le futur service.

Les entrées `*Donnees` ne sont pas converties automatiquement en graphes JPA. Le futur métier chargera les cibles par identifiant et contrôlera les droits, références et invariants.

## Garanties restant au Jalon 3

Le stockage ne crée pas encore de compte, de stage, d'étapes ou d'historique automatiquement. Le métier devra appliquer les règles déjà approuvées concernant un seul stage ouvert, la correspondance rôle/profil, les dates, l'ordre de progression, la dernière déclaration, la clôture, les auteurs et les droits. Il devra également vérifier qu'une déclaration validée appartient à son étape, et qu'un livrable contient une description ou une URL HTTP(S) valide.

La base impose les unicités et références structurelles. Deux tables de profils possédant chacune une clé unique ne suffisent pas à garantir l'exclusivité du rôle entre elles.

## Environnements

Les profils `local` et `test` restent séparés. Le premier utilise MariaDB native avec les variables de connexion documentées dans l'[architecture](../architecture.md#installation-locale). Les tests courants fonctionnent sur H2, sans service externe et sans Docker. Les contextes de tests utilisent des bases en mémoire distinctes pour éviter les interférences de schéma.

Les horodatages `Instant` sont manipulés en UTC avec `hibernate.jdbc.time_zone=UTC`. L'heure des réunions reste un `LocalDateTime` du fuseau métier Africa/Tunis. Les valeurs de test temporelles sont limitées aux microsecondes pour préparer MariaDB.

Le test natif est facultatif, désactivé par défaut et réservé à Adam. Il utilise uniquement la base `gestion_stages_persistence_test`, jamais `gestion_stages`. Les contrôles MariaDB complets et la concurrence native sont reportés au Jalon 5 si cette base n'est pas disponible.
