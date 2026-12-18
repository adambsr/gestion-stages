# Résultats du Jalon 2 — Persistance

Vérification du 18 décembre 2026 sur la branche `feature/metier-persistance`, issue de `8fef0b3`. Exécution sur Windows avec Oracle JDK 21.0.10, compilation cible Java 17 et Maven Wrapper 3.9.16. Spring Boot 3.3.13, Hibernate 6.5.3.Final et les dépendances du socle sont conservés.

## Résultat de la suite complète

Commande exécutée depuis `GestionStages/`.

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

**BUILD SUCCESS.** La suite compte 41 cas au total, dont 40 réussis et 1 ignoré. Aucun échec et aucune erreur. Le JAR `target/gestion-stages-0.0.1-SNAPSHOT.jar` a été produit.

| Classe | Cas réussis | Ignorés |
|---|---:|---:|
| `GestionStagesApplicationTests` | 1 | 0 |
| `ValidationMetierExceptionTest` | 2 | 0 |
| `MetierMapperTest` | 4 | 0 |
| `PersistanceRepositoryTest` | 33 | 0 |
| `MariaDbPersistenceTest` | 0 | 1 |
| **Total** | **40** | **1** |

Les 33 cas de persistance comprennent les invocations des tests paramétrés. Les rapports XML et texte détaillés sont disponibles localement sous `target/surefire-reports/`. Le journal de la vérification est `.jalon2-verification.log`, exclu de Git.

## Vérifications réalisées

- Le contexte démarre avec 11 entités et 11 repositories, une connexion H2 active et `open-in-view=false`. Aucun bean n'implémente encore `StageMetierI`.
- Les recherches par compte et e-mail ignorent la casse selon les méthodes prévues. Les tests contrôlent aussi les exclusions d'identifiant pour préparer les modifications.
- Les listes de référentiels sont triées. Les listes de stages combinent correctement priorité des stages non terminés, dates et identifiants, y compris en présence d'un stage sans encadrant.
- Les collections d'étapes et déclarations, les révisions successives et la version validée sont enregistrées puis relues après flush et clear.
- Les recherches imbriquées renvoient un résultat vide pour un mauvais parent. Les listes de suivi utilisent la date et l'identifiant dans l'ordre du contrat.
- La réaffectation modifie l'encadrant courant tout en conservant les créateurs de réunions, observations, validations et références d'historique.
- Les tests SQL vérifient l'unicité des e-mails, matricules, comptes de profil, déclarations validées et couples stage/ordre. Ils vérifient aussi champs non nuls, longueur SQL et clés étrangères, indépendamment de Jakarta Validation.
- Les tests Jakarta refusent les champs simples invalides, les ordres hors limites, une référence obligatoire manquante et les textes trop longs. Les bornes acceptées et un contenu accentué de 4 000 caractères sont relus.
- Une suppression d'enfant conserve les parents. Vider la collection inverse ne supprime pas une déclaration. Une suppression explicite de planification vide conserve les référentiels.
- Les deux méthodes de recherche verrouillée sont appelées dans une transaction et testées aussi avec un identifiant absent.
- Un rollback explicite annule l'ensemble compte/profil inséré dans une transaction.
- Les 11 mappings vers les vues existantes sont vérifiés, notamment identifiants de compte distincts du profil, champs facultatifs, auteurs après réaffectation et utilisation des DTO après fermeture de transaction.

## Contrats et périmètre

Les 30 fichiers Java partagés comprenant l'interface, les 20 DTO, les 5 enums et les 4 exceptions sont identiques au commit de départ. Les trois documents de contrat et le POM sont également inchangés.

Le [modèle persistant](../persistance.md) et le [diagramme de classes](../../uml/metier-persistance/classes-persistance.mmd) décrivent les associations, les limites des contraintes et les responsabilités du futur métier.

La compilation du projet utilise release 17. Le JAR contient le pilote MariaDB et ne contient pas H2. Les tests n'ont exigé aucun serveur, conteneur ni secret. L'exécution directement sous un JDK 17 et les postes des collègues n'ont pas été vérifiés dans cette session.

## MariaDB et limites restantes

Aucun serveur natif n'a été détecté à l'écoute du port local 3306 pendant cette session. Aucune base native dédiée n'a été utilisée. Le test MariaDB est donc ignoré par défaut et sa vérification est reportée au Jalon 5 selon l'autorisation reçue.

Le test natif fourni est une première vérification du schéma, des relations, de la précision temporelle, d'une requête de stages et de l'acquisition d'un verrou. Il exige `RUN_MARIADB_TESTS=true`, le profil `mariadb-test` et la base isolée `gestion_stages_persistence_test`. Le contrôle natif complet des contraintes, collations et verrous concurrents reste à réaliser par Adam. H2 n'est pas présenté comme une preuve de ces comportements MariaDB.

L'e-mail normalisé, les règles de dates, l'exclusivité rôle/profil, un seul stage ouvert, la création des trois étapes, l'appartenance de la déclaration validée, la validation de la dernière version et les autorisations restent au futur métier. L'essai des méthodes verrouillées ne démontre pas encore l'atomicité de ces règles sur l'ensemble d'une opération métier.

Les journaux incluent une violation d'unicité volontairement provoquée et attendue dans un test, ainsi que les avertissements habituels de chargement de Byte Buddy sous JDK 21. Ces messages ne correspondent pas à un échec de la suite.
