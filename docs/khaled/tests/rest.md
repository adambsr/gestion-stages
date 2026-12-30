# Recette de l’API REST de suivi — prototype historique

**Archive du Jalon 6.** Les commandes `csr-jwt-local`, les révocations en mémoire et le résultat 391/77 ci-dessous décrivent l'ancien prototype, pas la branche intégrée. Pour la livraison actuelle, consulter la [recette Jalon 7](../../rapport/recette-jalon7.md), lancer le profil `local` avec la clé `GESTION_STAGES_CSR_CLE`, et exécuter `node --test src/test/js/csr-api.test.mjs` sous Node 24.

Cette page conserve la recette historique du 27 décembre 2026. Pour le lancement actuel, utiliser le [guide d’installation](../../guides/installation-locale.md) et le [contrat de parité](../contrat-parite-ssr-csr.md).

Sur `feature/csr-admin-parity`, la recette HTTP du 30 décembre 2026 a utilisé un serveur embarqué et une base H2 isolée. Elle a couvert la connexion des trois rôles en JWT, la création et l’affectation en CSR, la modification en SSR et la relecture via REST. Les trois validations ont clôturé le stage après le refus d’une déclaration dépassée.

Dans Edge, les cinq écrans d’administration CSR ont affiché les données de recette. Le comparatif des listes de stages a couvert la largeur de bureau et le point de bascule des tableaux en fiches avec le zoom à 200 %. Une entreprise saisie dans le formulaire CSR est apparue en SSR. Les deux ordres de déconnexion ont préservé l’autre connexion après rechargement dans la même fenêtre privée. Le redémarrage MariaDB reste à vérifier.

## Correspondance des écrans sur la branche de parité

| SSR | CSR sous `/csr/admin/` | Actions |
|---|---|---|
| `/admin/etudiants`, `/admin/enseignants` | `etudiants.html`, `enseignants.html` | Liste, `?vue=nouveau`, `?vue=modifier&id=…`, suppression et activation depuis la liste |
| `/admin/entreprises` | `entreprises.html` | Liste, `?vue=nouveau`, `?vue=modifier&id=…`, suppression depuis la liste |
| `/admin/stages` | `stages.html` | Liste et `?vue=nouveau` |
| `/admin/stages/{id}` | `stages.html?vue=detail&id=…` | Fiche, démarrage et suppression selon l’état |
| Modification, affectation, état et historique d’un stage | `stages.html?vue=modifier`, `affectation`, `etat` ou `historique`, avec `&id=…` | Modification, affectation ou réaffectation, lecture de l’état et de l’historique |
| `/admin/statistiques` | `statistiques.html` | Totaux et répartition par état et encadrement |

## Recette historique du prototype

Les [routes et schémas du contrat HTTP V1](../../contrat-http.md) sont exercés avec MockMvc, les services métier réels et H2. Les tests ouvrent une session via le formulaire de connexion et récupèrent le jeton dans `GET /api/session`.

| Classe | Vérifications |
|---|---|
| `ContratRestTest` | Listes filtrées, détail, état, historique, tableaux vides et clés de réponse nulles. Identifiants, corps et types JSON invalides, champs inconnus, accès croisés et ressources absentes. Réponses `401`, `403`, `405` avec `Allow` et `415`, en distinguant les refus de sécurité des erreurs de routage. |
| `SuiviRestTest` | Création, modification et suppression d’une réunion, lecture d’une recommandation et dépôt d’un livrable. Révision d’une déclaration, refus de l’ancienne version sans ajout d’historique, réaffectation avec une session déjà ouverte et clôture après trois validations. |

## Commandes

```powershell
.\mvnw.cmd test "-Dtest=*RestTest"
.\mvnw.cmd clean verify
```

La vérification complète a réussi avec 391 tests exécutés, aucun échec et 77 tests ignorés. Elle inclut les cinq tests du contrat REST V1 et quatre tests du prototype JWT. Les variantes MariaDB n’ont pas été activées pendant cette exécution.

## Recette navigateur

Les pages HTML sous `static/csr` utilisent le client de la [proposition JWT](../proposition-contrat-jwt-csr.md). Les endpoints `/api/auth/csr/**` sont disponibles sur le même serveur avec le profil facultatif `csr-jwt-local`, réservé à la boucle locale. Sans ce profil, le contrat V1 et sa chaîne de sécurité restent actifs.

Sur une base MariaDB de démonstration dédiée, préparer les variables locales selon le [guide d’installation](../../guides/installation-locale.md#4-données-fictives-de-développement). Lancer ensuite l’application et ouvrir [la connexion CSR](http://127.0.0.1:8080/csr/connexion.html). Ouvrir [la connexion SSR](http://127.0.0.1:8080/login) pour l’administration.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local,demo,csr-jwt-local" "-Dspring-boot.run.arguments=--server.address=127.0.0.1"
```

Le prototype signe les JWT avec les primitives cryptographiques Java et une clé aléatoire propre au processus. La liste des révocations réside en mémoire. Un redémarrage invalide tous les JWT locaux de l’instance précédente. L’activation hors boucle locale est refusée. La démonstration HTTP sur la boucle locale n’ajoute pas `Secure` au cookie. Une requête HTTPS reçoit cet attribut.

`CsrJwtLocalRestTest` exerce la chaîne CSR locale sur H2, y compris l’indépendance avec la session SSR, le cookie `HttpOnly`, le rejet d’un JWT altéré, le CSRF et la révocation à la déconnexion. Le test Node vérifie les appels avec des réponses simulées, la transmission du CSRF et le refus de rejouer automatiquement une validation en conflit.

```powershell
node --experimental-default-type=module --test src/test/js/csr-api.test.mjs
```

### Résultat du 27 décembre 2026

Recette réussie dans Edge avec une instance portable MariaDB 10.11.16 et une base `gestion_stages_demo` isolée. Un seul serveur Spring Boot a servi les deux parcours avec `local,demo,csr-jwt-local`.

| Parcours | Résultat observé |
|---|---|
| Administration SSR | Création d’un étudiant et d’un stage, affectation de l’encadrant et démarrage. La session SSR seule reçoit `401` sur l’API de suivi. |
| Suivi CSR | Connexion avec le cookie JWT `HttpOnly`, déclaration et dépôt d’un livrable, publication d’un retour. Une mutation sans jeton CSRF reçoit `403`. Une déclaration révisée doit être relue avant validation. |
| Réaffectation et clôture | L’ancien encadrant reçoit `403` dès la requête suivante. Le nouvel encadrant valide les étapes restantes. Les deux pages CSR affichent le stage en lecture seule et l’historique indique sa clôture. |
| Déconnexion | Dans un contexte Edge contenant les deux cookies, la déconnexion CSR efface le cookie JWT. L’API renvoie ensuite `401`, le `JSESSIONID` reste identique et l’administration SSR demeure accessible. |

La première recette a détecté une rotation du `JSESSIONID` pendant des requêtes JWT. La chaîne CSR locale désactive désormais la gestion de session et utilise un dépôt de contexte qui ne persiste aucune authentification. Le test `CsrJwtLocalRestTest` couvre aussi une requête CSR portant les deux cookies. Après la correction, le parcours Edge et `mvnw.cmd verify` ont réussi. La suite complète a compté 391 tests exécutés, sans échec, et 77 ignorés. [Voir le stage terminé dans le CSR](csr-stage-termine.png).
