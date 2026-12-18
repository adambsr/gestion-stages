# Guide de développement — Khaled Cherif (REST/CSR)

Après livraison du Jalon 5, utiliser les services réels, MariaDB locale et la [base demo](installation-locale.md). Le contrôleur de session existe déjà. Les contrôleurs REST métier, les DTO HTTP et les pages CSR restent à réaliser.

## Branche et organisation

```powershell
git switch main
git pull --ff-only origin main
git switch -c feature/rest-csr
.\mvnw.cmd clean verify
```

Si la branche existe, la synchroniser avec le main validé avec Adam et préserver les contributions existantes. Les fichiers sont sous `web.rest`, ses sous-packages dto/request, dto/response, mapper, exception, et `static/csr`. Coordonner les styles de static/commun avec Afra.

Lire le [contrat HTTP](../contrat-http.md), le [contrat métier](../contrat-metier.md) et le [guide Security](../security.md), qui définit la connexion commune. Le TP ServiceWeb REST fournit la méthodologie des DTO, verbes et réponses ; le TP Stateful fournit l'authentification par session.

## Services disponibles

| Parcours | Appels de StageMetierI |
|---|---|
| Session | consulterMonCompte (déjà dans SessionController) |
| Listes | listerStagesEncadres pour ENSEIGNANT, listerMesStages pour ETUDIANT |
| Détail commun | consulterStage, getEtat, consulterHistorique |
| Réunions | listerReunions, ajouterReunion, modifierReunion, supprimerReunion |
| Retours | listerObservations, ajouterObservation |
| Progression | listerEtapes, listerDeclarations, declarerAvancement, validerEtape |
| Livrables | listerLivrables, deposerLivrable |

Les contrôleurs injectent StageMetierI par constructeur. Transformer les DTO HTTP de requête en records *Donnees et les *Vue en *Response. Le contrat HTTP fixe les champs et types exacts. Les identifiants et versions viennent des ressources sélectionnées, jamais d'un auteur, compte actif ou rôle envoyé par le client.

Suivre les routes imbriquées et verbes du contrat. Seul l'enseignant encadrant courant peut modifier les réunions, ajouter les retours et valider une déclaration. L'étudiant propriétaire peut réviser et déposer ses livrables. Le service contrôle l'appartenance, l'ordre des étapes et la dernière version. Une validation réussie de la troisième étape clôture le stage.

## Ordre proposé

1. Définir les DTO HTTP et mapper explicitement les vues.
2. Réaliser les lectures /api/stages, détail, suivi, état et historique.
3. Réaliser les mutations de réunion, observation, déclaration, validation et livrable.
4. Ajouter l'advice REST pour les erreurs MVC et métier, en respectant status, code, message et champs.
5. Développer les deux pages statiques et les modules api.js, commun.js, enseignant.js et etudiant.js. Tester les parcours et mutations sans rechargement complet.

Les réponses utilisent ISO pour les dates, UTC pour les Instant, les enums approuvés et les champs nuls inclus. Les listes vides sont des tableaux ; 204 n'a pas de corps. Refuser les champs de requête inconnus. Distinguer validation 400, absence 404, conflit 409, accès 403 et les erreurs HTTP convenues. Les filtres gèrent déjà 401 NON_AUTHENTIFIE et 403 CSRF_INVALIDE/ACCES_INTERDIT.

## Connexion et appels JavaScript

Ouvrir /login depuis Spring Boot. Le POST /login crée JSESSIONID puis redirige selon le rôle. Le serveur embarqué héberge aussi les pages /csr/enseignant.html et /csr/etudiant.html lorsqu'elles seront livrées.

Dans api.js, charger GET /api/session avec `credentials: "same-origin"` et `Accept: "application/json"`. Conserver en mémoire `csrf.headerName` et `csrf.token`. Les POST, PUT et DELETE utilisent cet en-tête dynamique ; ajouter Content-Type application/json si un corps est requis.

Le token est renouvelé à chaque nouvelle authentification. Après 401, retourner à /login. Après CSRF_INVALIDE, relire la session et demander une nouvelle soumission volontaire ; après ACCES_INTERDIT, fermer le détail inaccessible. Après CONFLIT, recharger les données et proposer une relecture. Utiliser textContent pour les données utilisateur et contrôler les liens HTTP(S). Le formulaire de logout envoie POST /logout avec le champ _csrf. Garder la session et les jetons dans le navigateur, sans stockage persistant.

Ne pas ouvrir les HTML directement via Live Server : la même origine Spring Boot est requise pour partager session, API et CSRF.

## Tests et recette

```powershell
.\mvnw.cmd test "-Dtest=*RestTest"
.\mvnw.cmd clean verify
```

Tester avec MockMvc les DTO, routes, erreurs, sessions, permissions, CSRF, mauvaises ressources imbriquées et réponses sans corps. Les doubles métier restent possibles pour des tests isolés. Pour l'intégration, les vrais comptes H2 et le fournisseur DAO permettent de se connecter via le formulaire et de récupérer un token réel. Un principal générique de test ne contient pas compteId.

Le dataset local demo fournit deux enseignants et deux étudiants aux périmètres distincts. Tester lecture de son stage, refus d'accès croisé, versions successives d'une déclaration, ancienne version refusée, réaffectation, conservation des auteurs, clôture et lecture de l'ancien stage. Les routes HTTP métier seront alors vérifiées avec les vrais services.

## Livraison

PR de feature/rest-csr vers main avec revue et clean verify. Khaled prépare les classes REST, les échanges physiques CSR, la séquence déclaration/validation, la documentation des endpoints, captures et résultats. Coordonner la navigation commune avec Afra et les adaptations du contrat ou de Security avec Adam.
