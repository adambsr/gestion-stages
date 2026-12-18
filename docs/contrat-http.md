# Contrat HTTP et CSR V1

**Responsable — Khaled Cherif.** Adam gère la chaîne de sécurité et ses erreurs. [Revue à trois](../Repartition_et_Contrat_SpringBoot.md) avant développement. Références communes — [métier](contrat-metier.md), [connexion SSR](contrat-ssr.md), [architecture](architecture.md).

## Conventions

Une seule origine, `/api` pour les services, `/csr` pour les pages. Session Spring Security `JSESSIONID` après `POST /login`. Envoyer `Accept: application/json`. Tout corps de requête métier est en `application/json` UTF-8. Les GET et DELETE sont sans corps. Une réponse 204 n'a pas de corps.

Les DTO de Khaled vivent sous `tn.iit.gestionstages.web.rest.dto.request` et `.response`. Le mapper convertit explicitement les entrées en `*Donnees` et les sorties `*Vue` en `*Response`. Les champs des exemples définissent le format. Les types, bornes et nullabilités suivent le [contrat métier](contrat-metier.md#validation-et-nullabilité). Un champ facultatif d'entrée absent vaut `null`. Les réponses incluent les clés nulles. Identifiants entiers positifs, listes sous forme de tableaux, y compris `[]`, énumérations en majuscules, dates ISO et horodatages UTC. Les URL fournissent les identifiants de ressources, sauf la version à valider dans `ValidationRequest`. Refuser les champs d'entrée inconnus, dont les tentatives d'imposer un auteur, un rôle ou un état.

Les exemples concernent le stage 12. Dans les tables, `B` remplace exactement `/api/stages/{stageId}`, `T` remplace `/api/stages/{stageId}/etapes/{etapeId}`. Les identifiants sont transmis au métier dans l'ordre du chemin, suivis des données éventuelles. `E` désigne ENSEIGNANT et `S` ETUDIANT. L'étoile impose l'affectation ou la propriété vérifiée à chaque appel.

## Session et CSRF

`GET /api/session` appelle `consulterMonCompte()` pour tout compte actif, y compris ADMIN. Ajouter le jeton fourni pour la requête par Spring Security. Réponse `200 SessionResponse` avec `Cache-Control: no-store`.

```json
{
  "id": 8,
  "email": "enseignant@example.test",
  "role": "ENSEIGNANT",
  "csrf": {"headerName": "X-CSRF-TOKEN", "token": "exemple-non-utilisable"}
}
```

`id` est l'identifiant du compte. Après connexion, `api.js` charge cette réponse, garde le jeton en mémoire et envoie `credentials: "same-origin"`. Pour POST, PUT et DELETE, ajouter l'en-tête désigné par `csrf.headerName` avec `csrf.token`. Pour quitter, soumettre un formulaire POST à `/logout` avec le champ `_csrf` et laisser le navigateur suivre la redirection. Ne jamais enregistrer ce jeton dans une URL, un journal ou un stockage persistant.

## Routes et correspondances

### Consultation

| Verbe et chemin | Accès | Méthode de StageMetierI | Réponse |
|---|---|---|---|
| GET `/api/stages` | E ou S | `listerStagesEncadres()` pour E, `listerMesStages()` pour S | 200 `StageResponse[]` |
| GET `B` | E*, S* | `consulterStage(stageId)` | 200 `StageResponse` |
| GET `B/etat` | E*, S* | `getEtat(stageId)` | 200 `EtatResponse` |
| GET `B/historique` | E*, S* | `consulterHistorique(stageId)` | 200 `HistoriqueResponse[]` |

### Réunions, observations et livrables

| Verbe et chemin | Accès | Corps | Méthode métier | Réponse |
|---|---|---|---|---|
| GET `B/reunions` | E*, S* | — | `listerReunions` | 200 `ReunionResponse[]` |
| POST `B/reunions` | E* | `ReunionRequest` | `ajouterReunion` | 201 `ReunionResponse` |
| PUT `B/reunions/{reunionId}` | E* | `ReunionRequest` | `modifierReunion` | 200 `ReunionResponse` |
| DELETE `B/reunions/{reunionId}` | E* | — | `supprimerReunion` | 204 |
| GET `B/observations` | E*, S* | — | `listerObservations` | 200 `ObservationResponse[]` |
| POST `B/observations` | E* | `ObservationRequest` | `ajouterObservation` | 201 `ObservationResponse` |
| GET `B/livrables` | E*, S* | — | `listerLivrables` | 200 `LivrableResponse[]` |
| POST `B/livrables` | S* | `LivrableRequest` | `deposerLivrable` | 201 `LivrableResponse` |

### Progression

| Verbe et chemin | Accès | Corps | Méthode métier | Réponse |
|---|---|---|---|---|
| GET `B/etapes` | E*, S* | — | `listerEtapes` | 200 `EtapeResponse[]` |
| GET `T/avancements` | E*, S* | — | `listerDeclarations` | 200 `DeclarationResponse[]` |
| POST `T/avancements` | S* | `AvancementRequest` | `declarerAvancement` | 201 `DeclarationResponse` |
| POST `T/validation` | E* | `ValidationRequest` | `validerEtape(stageId, etapeId, declarationId)` | 200 `EtapeResponse` |

Les routes administratives restent en SSR. Le service exige `EN_COURS` pour toute mutation du suivi. Après validation, relire le stage, les étapes et l'historique pour afficher une éventuelle clôture.

## Corps JSON des requêtes

### ReunionRequest

Le PUT remplace tous les champs modifiables. La date et l'heure sont locales à Tunis, sans suffixe de fuseau.

```json
{
  "dateHeure": "2027-03-12T10:30:00",
  "objet": "Suivi de la conception UML",
  "compteRendu": null
}
```

### ObservationRequest

`type` accepte `OBSERVATION` ou `RECOMMANDATION`.

```json
{"type": "RECOMMANDATION", "contenu": "Compléter le diagramme de classes."}
```

### AvancementRequest

Une révision utilise le même POST et conserve les versions antérieures.

```json
{"description": "Module principal réalisé."}
```

### ValidationRequest

Envoyer l'identifiant affiché pendant la lecture. Ne jamais substituer silencieusement une version plus récente.

```json
{"declarationId": 71}
```

### LivrableRequest

Au moins une description ou un lien valide. Aucun envoi multipart.

```json
{
  "titre": "Rapport intermédiaire",
  "description": "Première version du rapport de stage.",
  "lien": "https://example.org/rapport.pdf"
}
```

## Corps JSON des réponses

Chaque rubrique illustre un objet. Les endpoints de liste renvoient un tableau de ces objets dans l'ordre défini par le métier.

### StageResponse

```json
{
  "id": 12,
  "etudiantId": 3,
  "matriculeEtudiant": "IIT2026003",
  "nomEtudiant": "Ben Ali",
  "prenomEtudiant": "Amine",
  "entrepriseId": 4,
  "raisonSociale": "Entreprise Exemple",
  "enseignantId": 5,
  "nomEnseignant": "Mansour",
  "prenomEnseignant": "Leila",
  "sujet": "Application de gestion de stock",
  "dateDebut": "2027-02-01",
  "dateFin": "2027-05-31",
  "etat": "EN_COURS",
  "nombreEtapesValidees": 1,
  "nombreEtapes": 3
}
```

### EtatResponse

```json
{"stageId": 12, "etat": "EN_COURS"}
```

### HistoriqueResponse

```json
{
  "id": 35,
  "stageId": 12,
  "evenement": "DEMARRAGE",
  "auteur": "Administration",
  "roleAuteur": "ADMIN",
  "dateEvenement": "2027-02-01T08:00:00Z",
  "detail": "Démarrage du stage",
  "ancienEtat": "PLANIFIE",
  "nouvelEtat": "EN_COURS"
}
```

### ReunionResponse

```json
{
  "id": 45,
  "stageId": 12,
  "enseignantId": 5,
  "auteur": "Leila Mansour",
  "dateHeure": "2027-03-12T10:30:00",
  "objet": "Suivi de la conception UML",
  "compteRendu": null
}
```

### ObservationResponse

```json
{
  "id": 19,
  "stageId": 12,
  "enseignantId": 5,
  "auteur": "Leila Mansour",
  "type": "RECOMMANDATION",
  "contenu": "Compléter le diagramme de classes.",
  "dateCreation": "2027-03-12T10:00:00Z"
}
```

### EtapeResponse

```json
{
  "id": 32,
  "stageId": 12,
  "ordre": 2,
  "libelle": "Réalisation",
  "etat": "SOUMISE",
  "derniereDeclarationId": 71,
  "declarationValideeId": null,
  "validateurId": null,
  "dateValidation": null
}
```

Exemple après `POST /api/stages/12/etapes/32/validation` pour la version 71.

```json
{
  "id": 32,
  "stageId": 12,
  "ordre": 2,
  "libelle": "Réalisation",
  "etat": "VALIDEE",
  "derniereDeclarationId": 71,
  "declarationValideeId": 71,
  "validateurId": 5,
  "dateValidation": "2027-03-15T15:00:00Z"
}
```

### DeclarationResponse

```json
{
  "id": 71,
  "stageId": 12,
  "etapeId": 32,
  "etudiantId": 3,
  "description": "Module principal réalisé.",
  "dateDeclaration": "2027-03-15T14:00:00Z"
}
```

### LivrableResponse

```json
{
  "id": 24,
  "stageId": 12,
  "etudiantId": 3,
  "titre": "Rapport intermédiaire",
  "description": "Première version du rapport de stage.",
  "lien": "https://example.org/rapport.pdf",
  "dateDepot": "2027-03-15T14:30:00Z"
}
```

## Contrat des erreurs

Même enveloppe JSON sur `/api/**`, y compris dans les filtres de sécurité. `status` est le statut HTTP numérique. `champs` est un objet de messages par nom de champ ou `{}`. Le client interprète `code` et affiche `message` comme texte.

```json
{
  "status": 400,
  "code": "VALIDATION",
  "message": "Certaines données sont invalides.",
  "champs": {"titre": "Le titre est obligatoire."}
}
```

| HTTP | Code | Cas et traitement |
|---|---|---|
| 400 | `VALIDATION` | Identifiant, corps, champ ou enum invalide. Afficher les erreurs de saisie. |
| 401 | `NON_AUTHENTIFIE` | Session absente ou expirée. Le client retourne à `/login`. L'API répond en JSON sans redirection HTML. |
| 403 | `ACCES_INTERDIT` | Rôle insuffisant ou stage d'autrui. Fermer le détail devenu inaccessible. |
| 403 | `CSRF_INVALIDE` | Jeton manquant ou incorrect sur une mutation. Relire la session, demander une nouvelle soumission volontaire. |
| 404 | `INTROUVABLE` | Ressource absente ou enfant hors du parent demandé. |
| 405 | `METHODE_INTERDITE` | Verbe non pris en charge sur une route connue. |
| 409 | `CONFLIT` | Transition, doublon ou version dépassée. Recharger les données et demander une relecture. |
| 415 | `FORMAT_INVALIDE` | Corps envoyé avec un type de contenu non pris en charge. |
| 500 | `ERREUR_INTERNE` | Message générique sans trace ni données internes. |

Adam gère l'entrée d'authentification et les refus de sécurité. Khaled assure la traduction des exceptions MVC et métier via `@RestControllerAdvice`. Distinguer la session absente du jeton invalide lors du traitement d'une mutation. Ne jamais rejouer automatiquement une écriture refusée.

## Client et recette de Khaled

- `/csr/enseignant.html` liste uniquement les étudiants des stages affectés. Afficher le détail, les réunions modifiables, les livrables, les déclarations et leurs versions, le formulaire d'observation et la validation de la version consultée.
- `/csr/etudiant.html` affiche le stage courant et les anciens stages. Permettre les déclarations, révisions et dépôts autorisés. Afficher les étapes, les décisions, l'encadrant, les observations, recommandations, réunions et l'historique.
- `api.js` centralise session, CSRF, appels `fetch`, erreurs et traitement de 204. `commun.js` partage la navigation et le rendu commun. `enseignant.js` et `etudiant.js` pilotent les parcours. Afficher les données utilisateur avec `textContent`. Vérifier le protocole du lien avant de créer une ancre.
- Tester avec MockMvc et en navigateur les tableaux vides, champs et types, URI imbriquées, codes de succès et erreurs. Contrôler qu'un étudiant ne valide jamais, qu'un enseignant réaffecté perd son accès et que la validation de 71 après dépôt de 72 renvoie 409. Vérifier l'absence de données sensibles et le rafraîchissement du DOM sans rechargement intégral.
