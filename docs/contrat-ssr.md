# Contrat SSR V1

**Responsable — Afra Kout.** [Revue à trois](../Repartition_et_Contrat_SpringBoot.md) avant développement. Les règles et types proviennent du [contrat métier](contrat-metier.md). Adam fournit la sécurité. Khaled possède les [pages CSR et leurs appels HTTP](contrat-http.md).

## Navigation et accès

Les contrôleurs `@Controller` résident dans `tn.iit.gestionstages.web.ssr`, les formulaires dans `web.ssr.form` et le traitement des erreurs dans `web.ssr.exception`. Injecter `StageMetierI` par constructeur. Les noms de vue sont relatifs à `src/main/resources/templates/`, sans extension `.html`.

| Route | Accès et effet |
|---|---|
| GET `/login` | Public, `AccueilController` retourne `login`. Lire `param.error` et `param.logout` pour les messages. |
| POST `/login` | Formulaire URL-encodé, `username` contient l'e-mail, `password` et `_csrf`. Spring Security authentifie. Échec générique vers `/login?error`. |
| GET `/` | Authentifié. Rediriger l’administrateur vers `/admin/stages`. |
| GET `/admin` | ADMIN, redirection vers `/admin/stages`. |
| GET `/csr/enseignant.html` | ENSEIGNANT, page statique de Khaled. |
| GET `/csr/etudiant.html` | ETUDIANT, page statique de Khaled. |
| POST `/logout` | Formulaire avec `_csrf`, invalidation de session par Spring Security, redirection vers `/login?logout`. |

Sur la branche locale de parité, le formulaire SSR accepte uniquement ADMIN et redirige vers `/admin/stages`. La [connexion CSR](khaled/contrat-parite-ssr-csr.md) utilise son propre formulaire et son propre JWT. Toutes les routes `/admin/**` exigent ADMIN. Un visiteur anonyme d'une page protégée est redirigé vers `/login`. L'API suit ses propres règles JSON.

## Pages et formulaires

- `layout.html` fournit le titre, la navigation et le pied de page. Chaque page d'administration utilise `layout:decorate="~{layout}"` et `layout:fragment="content"`. Ranger les fragments sous `templates/fragments/`, le CSS commun sous `static/commun/css/` et les ressources SSR sous `static/ssr/`.
- Employer `th:each` pour les listes, `th:text` pour les données, `th:object`, `th:field` et `th:errors` pour les formulaires. Présenter explicitement les listes vides. Utiliser POST avec `th:action` et vérifier le champ CSRF généré. Demander confirmation avant suppression.
- Chaque formulaire accepte seulement les champs ci-dessous. `@Valid @ModelAttribute` est immédiatement suivi de `BindingResult`. Restreindre la liaison avec `@InitBinder`. Dates ISO `yyyy-MM-dd`, identifiants `Long` positifs, mots de passe jamais réaffichés. Utiliser `messages.properties` pour les erreurs de conversion.
- Utiliser `mode` valant `creation` ou `modification`, et `id` du chemin dans le modèle en édition. L'URL détermine la cible. Aucun champ de rôle, auteur, état ou identifiant de cible modifiable. Convertir les formulaires en types `*Donnees`.
- GET valide retourne 200. Après un POST réussi, rediriger en 302 vers le GET indiqué avec un message flash `succes`. Une actualisation ne rejoue aucune mutation.

## Référentiels

Chaque ligne fixe les substitutions du tableau de routes. `R` désigne le segment pluriel, `X` le singulier Java et `P` le pluriel Java.

| R | X / P | Contrôleur | Attribut et type de formulaire | Champs de base |
|---|---|---|---|---|
| `etudiants` | Etudiant / Etudiants | `EtudiantController` | `etudiant`, `EtudiantForm` | `matricule`, `nom`, `prenom`, `email`, `classe` |
| `enseignants` | Enseignant / Enseignants | `EnseignantController` | `enseignant`, `EnseignantForm` | `nom`, `prenom`, `email`, `specialite` |
| `entreprises` | Entreprise / Entreprises | `EntrepriseController` | `entreprise`, `EntrepriseForm` | `raisonSociale`, `adresse`, `email`, `telephone` |

Les champs de base sont des chaînes. Lors de la **création uniquement** d'un étudiant ou enseignant, ajouter `motDePasseInitial` et `confirmationMotDePasse`. Comparer les deux côté SSR et transmettre uniquement le premier en second argument de `ajouterEtudiant` ou `ajouterEnseignant`. Refuser toute modification de mot de passe par un formulaire d'édition. L'entreprise n'a pas de compte.

| Méthode et route | Appel métier | Vue et modèle ou redirection |
|---|---|---|
| GET `/admin/{R}` | `lister{P}()` | `admin/{R}/liste`, liste dans l'attribut nommé `{R}` |
| GET `/admin/{R}/nouveau` | Aucun | `admin/{R}/form`, formulaire vierge et `mode` |
| POST `/admin/{R}` | `ajouter{X}` | Vers `/admin/{R}` |
| GET `/admin/{R}/{id}/modifier` | `consulter{X}(id)` | `admin/{R}/form`, formulaire prérempli, `mode` et `id` |
| POST `/admin/{R}/{id}/modifier` | `modifier{X}(id, donnees)` | Vers `/admin/{R}` |
| POST `/admin/{R}/{id}/supprimer` | `supprimer{X}(id)` | Vers `/admin/{R}` |

Exemple — `GET /admin/enseignants/5/modifier` charge `consulterEnseignant(5L)`. La vue `admin/enseignants/form` reçoit `enseignant`, `mode="modification"` et `id=5`.

### Activation des comptes

`CompteController` reçoit `POST /admin/comptes/{id}/activation` depuis la liste des étudiants ou enseignants. `id` est le `compteId` de la ligne. Le seul champ fonctionnel est le booléen obligatoire `actif`. Appeler `definirActivationCompte(id, actif)`. Pour le retour, les formulaires peuvent ajouter à l'URL `?origine=etudiants` ou `?origine=enseignants`. Mapper ces valeurs vers les deux listes fixes. Sans ce paramètre facultatif, revenir à `/admin`. Refuser toute autre valeur avant mutation. La navigation ne détermine jamais les droits.

## Stages

`StageController` gère `/admin/stages`, abrégé `B`. Dans les chemins, `D` signifie `/admin/stages/{id}`.

- `stage` est un `StageForm` sur le formulaire de création ou d'édition. Il contient `Long etudiantId`, `Long entrepriseId`, `String sujet`, `LocalDate dateDebut` et `LocalDate dateFin`. Pour un stage en cours, afficher l'étudiant en lecture seule et conserver son identifiant. Le métier refuse un changement interdit.
- `stage` est un `StageVue` sur les pages de consultation ou d'affectation. Les listes `etudiants`, `entreprises` et `enseignants` proviennent respectivement de `listerEtudiants()`, `listerEntreprises()` et `listerEnseignants()`. Les options envoient les identifiants des profils ou entreprises.
- `affectation` est un `AffectationForm` contenant seulement `Long enseignantId`. Présélectionner l'encadrant courant si présent. Afficher les enseignants actifs.

| Méthode et chemin | Appel métier | Vue et attributs ou redirection |
|---|---|---|
| GET `B` | `listerStages()` | `admin/stages/liste` avec `stages` |
| GET `B/nouveau` | Listes de sélection | `admin/stages/form` avec `stage`, `etudiants`, `entreprises`, `mode` |
| POST `B` | `creerStage(donnees)` | Vers le détail de l'identifiant retourné |
| GET `D` | `consulterStage(id)`, `getEtat(id)`, `consulterHistorique(id)` | `admin/stages/detail` avec `stage`, `etat`, `historique` |
| GET `D/modifier` | `consulterStage(id)` et listes | `admin/stages/form` avec `stage`, `etudiants`, `entreprises`, `mode` et `id` |
| POST `D/modifier` | `modifierStage(id, donnees)` | Vers `D` |
| POST `D/supprimer` | `supprimerStage(id)` | Vers `B` |
| GET `D/affectation` | `consulterStage(id)`, `listerEnseignants()` | `admin/stages/affectation` avec `stage`, `enseignants`, `affectation` |
| POST `D/affectation` | `affecterEncadrant(id, enseignantId)` | Vers `D`, y compris en réaffectation |
| POST `D/demarrer` | `demarrerStage(id)` | Vers `D` |
| GET `D/etat` | `getEtat(id)` | `admin/stages/etat` avec `stageId`, `etat` |
| GET `D/historique` | `consulterStage(id)`, `consulterHistorique(id)` | `admin/stages/historique` avec `stage`, `historique` |
| GET `/admin/statistiques` | `StatistiqueController` appelle `consulterStatistiques()` | `admin/statistiques` avec `statistiques` |

Exemple du cours adapté à `GET /admin/stages/12/etat` — appeler `stageMetier.getEtat(12L)`, placer le résultat dans `model.addAttribute("etat", etat)` et l'identifiant dans `stageId`. La vue affiche `th:text="${etat}"`. Ne pas recalculer l'état à partir des dates ou du nombre d'étapes.

Afficher les six indicateurs du métier, y compris les zéros. Le détail du stage terminé est en lecture seule. Aucun bouton de clôture indépendante.

## Échecs et recette

| Situation | Réponse attendue |
|---|---|
| Erreur de conversion, validation du formulaire ou `ValidationMetierException` | 200 sur la même vue. Alimenter `BindingResult` par nom de champ, restaurer listes et mode, effacer les deux mots de passe. |
| `ConflitMetierException` sur formulaire | Réafficher le formulaire avec `erreur` et les mêmes attributs, sans écriture. |
| Conflit sur suppression, activation ou démarrage | Rediriger vers la liste ou le détail d'origine avec un message flash `erreur`. |
| Paramètre de chemin illisible ou origine inconnue | 400, `error/400`. |
| Accès interdit ou CSRF incorrect | 403, `error/403`, sans mutation. |
| Ressource absente | 404, `error/404`. |

Tester les substitutions des trois référentiels, la navigation de connexion, les champs permis, le rendu des erreurs, les redirections et les refus sans CSRF. Vérifier `etat`, l'historique, l'affectation puis la réaffectation et les statistiques. Utiliser MockMvc et un double du contrat uniquement dans les tests isolés. Exécuter `.\mvnw.cmd test "-Dtest=*SsrTest"` sur H2 dès livraison du socle et des tests SSR. La [procédure locale](architecture.md#installation-locale) ne requiert aucun conteneur.
