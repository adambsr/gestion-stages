# Jalon 3 — Couche métier

Implémentation sur `feature/metier-services`, depuis `b678690` (Jalon 2 fusionné). Les 41 signatures de `StageMetierI`, les 20 DTO, les 5 enums, les 4 exceptions, les trois contrats approuvés et les 11 entités sont conservés. Aucune dépendance ajoutée.

## Organisation issue des TP

Une seule classe `@Service StageMetierImpl` implémente le contrat. Son constructeur reçoit les repositories, `MetierMapper`, `ActeurCourant`, `PasswordEncoder`, le validateur Jakarta et `EntityManager`. Cette organisation reprend la séparation interface/implémentation des TP IoC, l'injection par constructeur et les transactions de la couche métier des TP d'architecture. Le mapper existant construit les vues dans la transaction ; aucun objet JPA n'est retourné.

`@Transactional(readOnly = true)` s'applique à la classe. Chaque mutation redéfinit `@Transactional(isolation = Isolation.READ_COMMITTED)`, propagation REQUIRED. Le niveau explicite évite de réutiliser une ancienne photographie après l'attente d'un verrou ; le comportement natif MariaDB reste à vérifier au Jalon 5. Un appel depuis une transaction externe participe à celle-ci ; les futurs contrôleurs appellent directement le service.

Le helper privé `ecrire` force le flush avant le retour et traduit les violations d'intégrité et conflits de verrou en `ConflitMetierException`. Il n'ouvre aucune transaction. Une exception métier annule aussi les événements de l'opération. Les validations Jakarta portent sur l'entité déproxifiée ; les profils sont validés avant toute requête susceptible de déclencher un flush automatique.

## Identité et droits métier

`ComptePrincipal` hérite de `User` et porte le `compteId` stable. `ActeurCourant` accepte uniquement ce principal authentifié dans `SecurityContextHolder`, puis recharge le compte. Un contexte absent, anonyme, incompatible, un compte supprimé ou inactif donnent `AccesInterditException`. Les autorités mémorisées ne remplacent pas le rôle relu en base.

L'administrateur gère les référentiels, les comptes de profil et les stages ; il consulte aussi leur état, historique et statistiques. L'enseignant intervient sur les stages dont il est l'encadrant courant. L'étudiant intervient sur ses propres stages. Les listes détaillées de suivi sont réservées à ces deux derniers rôles. Les identifiants d'enfants sont recherchés avec l'identifiant du parent ; un enfant d'un autre parent donne `RessourceIntrouvableException`, même si les deux stages sont accessibles.

La réaffectation prend effet à l'appel métier suivant. Les réunions existantes restent modifiables par le nouvel encadrant et conservent leur créateur ; observations, validations et événements gardent leurs auteurs. La suppression d'un profil référencé, même seulement dans l'historique, est refusée.

Cette intégration minimale prépare le Jalon 4. Il n'y a encore ni `CompteUserDetailsService`, ni connexion applicative, ni configuration de session, CSRF ou filtre dédiée. Les tests installent eux-mêmes un principal fictif authentifié. L'auto-configuration HTTP de Spring Security reste active.

## Comptes et validations

Les comptes d'étudiant et d'enseignant sont créés avec leur profil dans la même transaction, actifs et avec un rôle fixé par l'opération. Les e-mails de compte sont nettoyés et mis en minuscules avec `Locale.ROOT`. L'unicité de l'e-mail et du matricule est contrôlée, puis garantie par les contraintes SQL existantes. Une modification de profil conserve le hash du mot de passe.

`EncodageConfig` déclare le `PasswordEncoder` BCrypt de Spring Security, avec son coût par défaut de 10. Le mot de passe initial doit avoir au moins 8 caractères et au plus 72 octets UTF-8 ; ses espaces sont préservés. Aucun mot de passe en clair ne rejoint les entités, DTO, événements ou journaux applicatifs. Les hashes sont réservés à la persistance et au principal de sécurité.

Les champs sont nettoyés, les facultatifs vides deviennent null. Les contraintes de taille et de présence viennent du modèle existant. Les dates du stage doivent former une période valide ; une réunion doit appartenir à cette période. Modifier une période ne doit pas exclure une réunion existante. Un livrable exige un titre et au moins une description ou un lien absolu HTTP(S).

Une désactivation est refusée lorsqu'un stage non terminé utilise le profil. Cette opération ne concerne pas les comptes administrateurs. Les erreurs de saisie utilisent `ValidationMetierException` avec les champs concernés ; l'absence d'une ressource, le refus d'accès et les conflits utilisent les trois autres exceptions approuvées.

## Cycle du stage et suivi

La création produit atomiquement un stage PLANIFIE, sans encadrant, ses trois étapes A_FAIRE et son événement de création :

1. Analyse et cadrage.
2. Réalisation.
3. Finalisation et rapport.

Un étudiant ne peut avoir qu'un stage non terminé. Le démarrage par l'administrateur exige un encadrant, deux comptes actifs et les trois étapes initiales. L'étudiant peut être remplacé uniquement en planification et si le nouvel étudiant est disponible. Un stage terminé est en lecture seule. Une planification sans suivi peut être supprimée : historique et étapes sont supprimés explicitement avant le stage, sans cascade vers les référentiels.

Toutes les écritures de suivi exigent EN_COURS. Seule la première étape non validée accepte une déclaration. Chaque révision ajoute une ligne et conserve les versions antérieures. L'état devient SOUMISE. L'enseignant doit transmettre l'identifiant de la dernière déclaration effectivement consultée ; une ancienne version provoque un conflit. La validation enregistre déclaration, enseignant et date, puis rend l'étape VALIDEE. La troisième validation clôture automatiquement le stage et ajoute l'événement de clôture dans la même transaction.

Réunions, observations/recommandations et livrables enregistrent leurs auteurs. Les événements couvrent création, modification, affectation/réaffectation, démarrage, réunions, observations, déclarations, validations, dépôts et clôture. Leurs détails contiennent des libellés techniques et identifiants, sans recopier le contenu des saisies. Réaffecter le même encadrant est sans effet supplémentaire. Les six statistiques sont calculées à partir d'une seule lecture des stages.

## Concurrence

La seule extension de repository est `CompteRepository.chercherPourMiseAJour`, avec `@Lock(PESSIMISTIC_WRITE)`. Elle complète les verrous étudiant et stage du Jalon 2, sans changer le schéma.

L'ordre commun d'acquisition est : comptes participants par identifiant croissant, étudiants concernés par identifiant croissant, puis stage. Les changements de profil et d'activation utilisent également le verrou de compte. Une création protège compte puis étudiant. Un transfert protège ancien et nouvel étudiant. Une affectation protège aussi le nouveau compte enseignant.

Après attente, les entités sont rafraîchies explicitement. Si les participants du stage ont changé depuis la lecture préparatoire, l'opération est refusée afin de recommencer avec le bon ensemble de verrous. Les droits, l'état et les versions de déclaration sont contrôlés après acquisition. Ce protocole sérialise les mutations d'un même stage et coordonne affectation et activation. Aucun mécanisme de nouvelle tentative automatique n'est ajouté.

Les tests H2 utilisent des transactions et contextes authentifiés distincts par thread, des barrières et des attentes bornées. Ils vérifient les résultats et les lignes réellement conservées. Ils ne prouvent pas les collations ni les comportements de verrouillage de MariaDB.

Voir les [résultats et la couverture H2](tests/metier.md), la [configuration Security](../security.md) du Jalon 4 et les [tests MariaDB](tests/integration.md) du Jalon 5. Afra conserve le parcours Maven/H2 autonome, puis MariaDB native pour le lancement local.
