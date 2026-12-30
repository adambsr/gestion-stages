# Jalon 7 — matrice de conformité et recette finale

**Révision étudiée :** `feature/csr-admin-parity` depuis `main` (`bc52dab`). **Source prioritaire :** `Projet Spring Boot.pdf`, pages 1 à 4, puis `Notes Projet Zayeni.txt`, contrats et TP. **Semestre de couverture :** S1 2026–2027, confirmé par Adam. Le pied de page S2 de l'énoncé est contradictoire et ne sera pas repris sur la couverture.

## Exigences et preuves

| Exigence de l'énoncé | Implémentation examinée | Preuve actuelle / contrôle final |
|---|---|---|
| Architecture modulaire Spring Boot, MVC, Thymeleaf, JPA et REST/CSR | Une application Java 17, `web.ssr` et `web.rest`, contrat `StageMetierI`, repositories JPA et MariaDB | Compilation, H2 et recette HTTP isolée réussies ; [UML](../uml/README.md) à rendre visuellement avant le rapport final |
| Administrateur : étudiants et enseignants | CRUD et activation SSR/CSR sur les mêmes services | Tests SSR/REST et création CSR dans `recette-jalon7.py` ; parcourir tous les formulaires en navigateur avant dépôt |
| Administrateur : entreprises | CRUD SSR/CSR | Création, modification et suppression CSR vérifiées sur projet isolé ; lecture SSR vérifiée pour le même enregistrement |
| Administrateur : affectation d'un enseignant à un étudiant | Affectation portée par le stage, réaffectation et transfert immédiat des droits | Recette HTTP isolée : ancien enseignant refusé, nouveau autorisé |
| Administrateur : stages et statistiques | Liste, détail, état, historique et six compteurs SSR/CSR | HTTP : même stage et mêmes compteurs après clôture ; persistance vérifiée après restart et recréation |
| Enseignant : étudiants affectés et réunions | Liste filtrée ; lecture, création, modification et suppression de réunions | Tests `SuiviRestTest` ; recette HTTP : liste filtrée et création ; navigation finale à vérifier |
| Enseignant : observations, recommandations et validation | Deux types de retour, validation d'une version consultée, trois étapes ordonnées | Recette HTTP : les deux retours, 409 sur ancienne version, clôture à la troisième validation |
| Étudiant : stage, avancement et livrables | Stage courant et ancien, déclarations et révisions, descriptions ou liens, lecture des retours | Recette HTTP : liste, deux versions, livrable, retours et refus d'écriture après clôture ; test de lien seul dans suite Java |
| Collaboration GitHub à trois | Commits/branches d'Afra, Khaled et Adam et PR précédentes | Historique conservé ; revue formelle de la proposition JWT/parité sur la révision finale à consigner avant fusion |
| Docker et Compose | `app`, `db`, volume nommé, port limité à la boucle locale | Projet séparé `gestion-stages-jalon7`, port 18082 : démarrage, restart et recréation avec volume conservé ; projet existant 8081 non touché |
| Rapport de 15 à 20 pages et vidéo à trois | [Brouillon de rapport](rapport.md), [sources UML](../uml/README.md), [livraison](livraison.md) | Export PDF, mesure des pages, rendu des figures et enregistrement vidéo restent des portes de livraison |

Les notes du professeur demandent explicitement un contrat métier commun, le découpage logique et physique, les transitions d'état et des pages cohérentes. `StageMetierI`, les fragments/layout Thymeleaf et les diagrammes couvrent ces points. Les exemples du contrat vont au-delà du minimum de l'énoncé : stage planifié puis démarré, historique immuable, versions et réaffectation.

## Revue de la branche

Le diff `main...feature/csr-admin-parity` porte sur 130 fichiers : JWT, CSRF CSR, révocation persistante, contrôleurs et DTO REST, écrans CSR, styles partagés, adaptations SSR, configuration Compose, tests et documentation. La séparation des chaînes garde le fournisseur DAO/BCrypt d'Adam, déplace l'authentification par session dans `web.ssr.auth` et ajoute `web.rest.auth` pour le JWT. Les contrôleurs SSR d'Afra continuent d'appeler directement `StageMetierI`. Les contrôleurs REST de Khaled appellent le même contrat et la même base. Les tests Java existants couvrent le routage, les rôles, la session, le JWT, CSRF, les erreurs et le métier ; les trois tests Node couvrent le chargement des modules et le parcours client simulé.

| Zone du diff | Revue d'intégration |
|---|---|
| Backend d'Adam modifié par l'intégration | `SecurityConfig` conserve DAO/BCrypt et délègue les filtres à deux chaînes ; `CompteUserDetailsService` recharge le compte actif. `RevocationCsr` et `RevocationsCsr` ajoutent une table persistante. Les signatures de `StageMetierI` et les règles de `StageMetierImpl` ne changent pas. Les tests H2 et MariaDB native ont réussi. |
| SSR d'Afra | `AccueilController` redirige uniquement ADMIN ; la configuration session est déplacée sous `web.ssr.auth`, la page de connexion pointe vers le CSR et le thème est partagé sous `static/commun`. Les contrôleurs métier SSR et leurs formulaires restent inchangés ; les 111 cas SSR font partie de la suite H2 réussie. |
| REST/CSR de Khaled | Contrôleurs d'administration et de suivi, DTO, erreurs JSON, JWT/CSRF, pages et modules JavaScript. La recette HTTP confirme la même base et les deux ordres de logout. La revue visuelle manuelle des écrans reste ouverte. |
| Déploiement et tests | Compose transmet une clé externe, garde MariaDB interne et publie le port sur la boucle locale ; les tests de sécurité emploient les vraies pages CSR. Les variantes natives demeurent opt-in avec contrôle strict avant `create-drop`. |

**Bloquants de remise encore ouverts :** accord formel à trois sur le contrat de parité/JWT et vidéo à trois. Le rapport Markdown est préparé ; la génération du PDF a été exclue de cette intervention à la demande d'Adam. Aucun défaut fonctionnel ou de sécurité bloquant n'a été constaté dans les contrôles exécutés. L'amélioration cosmétique et le refactoring sans lien sont facultatifs.

## Résultats observés le 30 décembre 2026

| Contrôle | Résultat |
|---|---|
| `mvnw.cmd clean verify` sur H2 | `BUILD SUCCESS`, 459 recensés, 382 réussis, 77 suites MariaDB opt-in ignorées, zéro échec ou erreur ; JAR produit |
| `node --test src/test/js/csr-api.test.mjs` sous Node 24.19.0 | 3 réussis, zéro échec |
| Recette HTTP `scripts/recette-jalon7.py` | Réussie sur projet Compose isolé avec données fictives : trois rôles, parité d'administration, versions, droits, clôture, statistiques et deux ordres de déconnexion |
| Redémarrage du conteneur `app` | Stage 3 terminé, historique et statistiques relus par HTTP ; agrégats SQL stage terminé/révocation = 1/1 avant et après |
| Recréation des conteneurs `app` et `db` | Même volume nommé conservé ; mêmes contrôles HTTP et agrégats SQL = 1/1 |
| JWT révoqué après redémarrage de `app` | Le cookie capturé avant la déconnexion a reçu 401 après redémarrage, avec la même clé et la révocation conservée en base. |
| MariaDB native sur port 13306 | Premier lancement bloqué **avant toute modification de schéma** par les grants PUBLIC `test*` de l'installation fraîche. Après retrait de ces droits sur cette seule instance isolée : `BUILD SUCCESS`, 257 tests réussis, zéro échec, erreur ou cas ignoré. |
| Recréation de `app` sans variables de provisioning | `ADMIN_EMAIL` et `ADMIN_PASSWORD` vides dans le conteneur isolé, ancien administrateur toujours authentifiable, stage 9 terminé et historique/statistiques conservés. |
| UML | Les 12 sources Mermaid ont été analysées et rendues en SVG ; les figures de paquetages, états et séquence CSR ont été inspectées et ajustées pour la lisibilité. |
| Navigateur Edge automatisé | 17 contrôles réussis : connexion SSR, connexion des trois rôles CSR, cinq pages d'administration CSR, données chargées et absence de débordement horizontal à 1365 et 390 px ; aucune erreur JavaScript de page. Aucun autre contrôle navigateur demandé. |

Le projet Compose existant sur 8081, son `.env`, sa clé et ses volumes n'ont pas été utilisés pour les mutations. Le projet Jalon 7 possède son propre fichier privé ignoré, son propre port et son propre volume. Ne pas publier `docker compose config` interpolé, les cookies, les mots de passe, les JWT, les clés, les hashes ou les traces brutes dans les preuves.

## Contrôles finaux à consigner

- Pour une démonstration filmée, choisir un parcours représentatif avec données fictives et masquer tout identifiant sensible. Les actions et refus des trois rôles sont couverts par la recette HTTP et les suites Java ; le contrôle navigateur supplémentaire est clos à la demande d'Adam.
- Relire les [UML rendus](../uml/README.md) et contrôler les figures à la taille de remise. La production du PDF est laissée à l'équipe, conformément à la consigne d'Adam pour cette intervention.
- Vérifier `git diff --check`, les fichiers suivis, les liens de documentation, le contenu du JAR et l'absence de secrets. Rejouer H2 et Node après toute correction de code, puis consigner les chiffres définitifs.
