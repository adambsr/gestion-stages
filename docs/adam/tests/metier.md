# Résultats du Jalon 3 — Métier

Vérification du 18 décembre 2026 sur `feature/metier-services`, issue de `b678690`. Windows, Oracle JDK 21.0.10, release Java 17, Maven Wrapper 3.9.16, Spring Boot 3.3.13 et Hibernate 6.5.3.Final. Aucune dépendance ajoutée.

## Suite complète

Commande depuis `GestionStages/` :

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

**BUILD SUCCESS.** 183 cas au total : 182 réussis, 1 ignoré, aucun échec ni erreur. Le JAR `target/gestion-stages-0.0.1-SNAPSHOT.jar` est produit. Les rapports détaillés sont sous `target/surefire-reports/` ; le journal local `.jalon3-verification.log` est exclu de Git.

| Classe | Réussis | Ignorés |
|---|---:|---:|
| `GestionStagesApplicationTests` | 1 | 0 |
| `StageMetierTest` | 134 | 0 |
| `ConcurrenceMetierTest` | 8 | 0 |
| `ValidationMetierExceptionTest` | 2 | 0 |
| `MetierMapperTest` | 4 | 0 |
| `PersistanceRepositoryTest` | 33 | 0 |
| `MariaDbPersistenceTest` | 0 | 1 |
| **Total** | **182** | **1** |

Les cas métier comprennent les invocations paramétrées. Les premières exécutions ont corrigé un doublon d'e-mail de fixture, la validation d'un compte proxifié et l'ordre de validation avant flush automatique. Le parcours CRUD vérifie désormais les modifications de compte existant et le rollback des profils invalides. Les violations SQL attendues dans les tests de contraintes et de concurrence ne constituent pas des échecs.

## Couverture des 41 opérations

Les tests utilisent le service Spring réel, les 11 repositories réels et H2 ; aucun mock de repository ni transaction englobante automatique dans les classes métier. Le test paramétré sans identité couvre chacune des 41 signatures. Un second test paramétré couvre chaque combinaison de méthode et rôle interdit. Les scénarios suivants vérifient les chemins autorisés et les règles.

| Opérations | Scénarios de `StageMetierTest` |
|---|---|
| `consulterMonCompte`, `definirActivationCompte` | Identité stable, rôle/activation relus en base, comptes absents, activation de profils et refus pour administrateur ou profil utilisé. |
| `listerEtudiants`, `consulterEtudiant`, `ajouterEtudiant`, `modifierEtudiant`, `supprimerEtudiant` | CRUD des référentiels, unicité, normalisation, validation, hachage et suppression référencée. |
| `listerEnseignants`, `consulterEnseignant`, `ajouterEnseignant`, `modifierEnseignant`, `supprimerEnseignant` | CRUD, compte atomique, hash conservé, validation et auteurs historiques conservés. |
| `listerEntreprises`, `consulterEntreprise`, `ajouterEntreprise`, `modifierEntreprise`, `supprimerEntreprise` | Listes vides, CRUD, champs facultatifs, identifiants absents et entreprise utilisée. |
| `listerStages`, `creerStage`, `modifierStage`, `supprimerStage`, `affecterEncadrant`, `demarrerStage`, `consulterStatistiques` | Planification, trois étapes, stage ouvert unique, transfert, affectation sans doublon d'événement, réaffectation, démarrage, dates, suppression et totaux avant/après clôture. |
| `listerStagesEncadres`, `listerMesStages`, `consulterStage`, `getEtat`, `consulterHistorique` | Filtrage, accès croisés, états, historique trié, événements et accès retiré après réaffectation. |
| `listerReunions`, `ajouterReunion`, `modifierReunion`, `supprimerReunion` | CRUD pendant le suivi, dates, mauvais parent, modification par le nouvel encadrant et créateur conservé. |
| `listerObservations`, `ajouterObservation` | Observation et recommandation, lecture étudiant, auteur conservé après réaffectation. |
| `listerEtapes`, `listerDeclarations`, `declarerAvancement`, `validerEtape` | Ordre des étapes, révisions conservées, dernière déclaration, mauvais parent, validation et clôture automatique. |
| `listerLivrables`, `deposerLivrable` | Description seule, lien seul, liens invalides, lecture et refus sans trace. |

Les scénarios vérifient aussi les écritures interdites avant démarrage/après clôture, les erreurs sans écritures partielles et l'annulation explicite par `TransactionTemplate` des comptes/profils, stages, étapes et événements. Les vues restent utilisables après la transaction. Les limites BCrypt sont vérifiées avec des caractères UTF-8, les espaces et des salts distincts.

## Huit scénarios concurrents

`ConcurrenceMetierTest` utilise deux threads, chacun avec son principal et sa transaction réelle. Les tâches sont libérées ensemble par une barrière ; les attentes sont bornées, sans temporisation arbitraire.

1. Deux créations pour le même étudiant : un stage, trois étapes, un événement.
2. Création et transfert vers le même étudiant : au plus un stage ouvert.
3. Deux validations : une seule décision et un événement.
4. Révision et validation : résultat conforme à la dernière version consultée.
5. Réaffectation et écriture de l'ancien encadrant : auteur conservé si l'écriture précède le transfert ; accès refusé après le transfert.
6. Désactivation et affectation : aucun encadrant inactif affecté.
7. Deux profils avec le même e-mail : un seul compte/profil créé, aucun orphelin.
8. Créations pour deux étudiants distincts : les deux réussissent.

## Limites et périmètre

Les contrats Java partagés, les trois contrats documentaires, le POM et les entités sont préservés. Une méthode de verrou de compte complète les deux verrous existants. Le test du contexte exige maintenant une seule implémentation métier proxifiée.

Le contrôle du JAR confirme un bytecode de version 61 (Java 17), la présence du pilote MariaDB et l'absence de H2. `git diff --check` est sans erreur. HEAD reste `b678690` sur `feature/metier-services`.

Le test MariaDB natif reste ignoré par défaut ; sa vérification est reportée au Jalon 5 conformément à l'autorisation reçue. H2 ne démontre pas les collations et verrous natifs. Les tests et le build ne requièrent ni Docker, ni serveur, ni secret local. L'exécution sous JDK 17 et sur les postes des collègues reste à faire.

Les contrôles sont ceux de la couche métier. La connexion réelle, les sessions, CSRF et les filtres seront testés au Jalon 4. Aucun contrôleur, template, client CSR ou fichier Docker ajouté. Aucun commit, push ou merge effectué.
