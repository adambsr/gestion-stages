# Proposition de contrat — Parité de l’administration SSR et CSR

Statut : implémenté sur `feature/csr-admin-parity`, en attente de revue formelle de la même révision par Afra Kout, Ahmed Adam Boussarsar et Khaled Cherif avant fusion. Cette mention ne vaut pas accord des trois membres.

## Périmètre

Une application Spring Boot, une origine et une base. Afra conserve ses pages Thymeleaf, les URL `/admin/**` et leurs actions. Khaled ajoute les mêmes parcours d’administration sous `/csr/admin/` et conserve les parcours CSR enseignant et étudiant. Les pages CSR sont des documents HTML statiques. JavaScript charge les données et soumet les actions avec `fetch`, puis met à jour le DOM. Les deux interfaces reprennent les composants visuels d’Afra. Seuls les styles réellement communs sont extraits vers `static/commun`, sans changement visuel des pages SSR.

| Parcours SSR existant | Équivalent CSR | Couverture |
|---|---|---|
| `/login` | `/csr/connexion.html` | Connexion, erreurs et navigation vers l’autre interface |
| `/admin/etudiants`, `/admin/enseignants` | `/csr/admin/etudiants.html`, `/csr/admin/enseignants.html` | Liste, création, modification, suppression, activation et désactivation |
| `/admin/entreprises` | `/csr/admin/entreprises.html` | Liste, création, modification et suppression |
| `/admin/stages` et ses sous-routes | `/csr/admin/stages.html` | Liste, création, détail, modification, suppression, affectation, réaffectation, démarrage, état et historique |
| `/admin/statistiques` | `/csr/admin/statistiques.html` | Les mêmes indicateurs, calculés par le métier |

Les formulaires, détails, confirmations et retours d’erreur sont accessibles dans chaque rubrique CSR. Le navigateur ne calcule ni les droits, ni les transitions, ni les statistiques.

## API d’administration proposée

Le préfixe `/api/admin` exige un JWT d’administrateur. Chaque contrôleur appelle `StageMetierI`, avec DTO et mapping explicites. La chaîne SSR continue d’appeler ces mêmes opérations sans passer par HTTP. Les opérations métier, leurs signatures et leurs règles restent celles du [contrat métier V1](../contrat-metier.md).

| Méthode | Route sous `/api/admin` | Résultat |
|---|---|---|
| `GET` | `/{etudiants,enseignants,entreprises,stages}` | `200`, tableau de vues de la ressource |
| `POST` | `/{etudiants,enseignants,entreprises,stages}` | `201`, vue créée et `Location` vers son URI REST |
| `GET`, `PUT`, `DELETE` | `/{etudiants,enseignants,entreprises,stages}/{id}` | `200` avec la vue pour la lecture et la modification, `204` pour la suppression |
| `PUT` | `/comptes/{compteId}/activation` | Corps `{ "actif": true }` ou `{ "actif": false }`, `204` |
| `PUT` | `/stages/{stageId}/affectation` | Corps `{ "enseignantId": 12 }`, `200` avec le stage |
| `POST` | `/stages/{stageId}/demarrage` | Sans corps, `200` avec le stage démarré |
| `GET` | `/stages/{stageId}/etat`, `/stages/{stageId}/historique` | `200`, objet d’état ou tableau d’événements au format HTTP V1 |
| `GET` | `/statistiques` | `200`, compteurs de `StatistiquesStages` |
| `GET` | `/compte` | `200`, e-mail du compte courant pour le bandeau d’administration |

Les corps de création et de modification reprennent les champs des types `EtudiantDonnees`, `EnseignantDonnees`, `EntrepriseDonnees` et `StageDonnees`. Pour un étudiant ou un enseignant, le `POST` exige en plus `motDePasseInitial`. Le `PUT` refuse ce champ. La confirmation de saisie appartient au formulaire. Les vues JSON reprennent les champs des vues métier correspondantes et les formats de date V1. Aucun mot de passe ni hash dans une réponse. Les listes sans résultat valent `[]`. Les identifiants sont positifs et les champs inconnus sont rejetés.

Les erreurs suivent le [contrat HTTP V1](../contrat-http.md), avec `status`, `code`, `message` et `champs`. Un rôle valide mais insuffisant donne `403`. Ressource absente, validation, conflit de référence et transition impossible conservent les règles V1. Les routes `/api/stages` et `/api/stages/**` gardent leur périmètre enseignant et étudiant actuel.

## Authentification et intégration

- Le socle d’Adam conserve l’identité, le fournisseur DAO, BCrypt et l’autorisation métier. Les chaînes produisent le même `ComptePrincipal`. Les deux relisent le compte actif par identifiant stable.
- La chaîne SSR d’Afra accepte le rôle administrateur à `/login`, crée la session `JSESSIONID` et garde CSRF sur les formulaires. Elle possède `/`, `/login`, `/logout`, `/admin/**` et la compatibilité administrateur de `GET /api/session`.
- La chaîne de Khaled traite en priorité `/csr/**`, `/api/auth/csr/**`, `/api/admin/**`, `/api/stages` et `/api/stages/**`. Elle ne charge ni ne crée de session HTTP. `POST /api/auth/csr/login` reçoit `{ "email": "…", "motDePasse": "…" }` et répond `200` avec le rôle `ADMIN`, `ENSEIGNANT` ou `ETUDIANT`. Le client utilise une destination fixe par rôle et recharge son CSRF après connexion. La chaîne applique le rôle `ADMIN` à `/csr/admin/**` et `/api/admin/**`, et vérifie le rôle approprié pour chaque parcours de suivi.
- Utiliser les composants JWT de Spring Security, une clé configurée hors du dépôt et un jeton d’accès de 15 minutes en cookie `HttpOnly`, `SameSite=Lax`, `Secure` sous HTTPS. Garder une exception de développement sur boucle locale. Vérifier signature, expiration, émetteur et audience. `GET /api/auth/csr/csrf` fournit un jeton CSRF sans session, lié au JWT après connexion. La connexion, la déconnexion et les mutations exigent son en-tête. `POST /api/auth/csr/logout` renvoie `204`, efface les cookies CSR et révoque l’identifiant du JWT jusqu’à expiration. Le stockage de révocation conserve uniquement l’identifiant et l’expiration. Une déconnexion laisse l’autre interface active.
- Après validation, intégrer ensemble les deux chaînes et retirer le repli CSR sur session V1. Adapter les guides, les matrices de droits et les tests dans le même lot. Le prototype JWT local et les autres fichiers devenus inutiles sont retirés seulement après vérification des références et réussite des deux parcours.

## Recette proposée

1. Vérifier chaque écran dans le tableau en SSR et en CSR, aux largeurs bureau et mobile. Vérifier le rendu des erreurs de formulaire, états vides et confirmations.
2. Créer et affecter un stage en CSR, le modifier en SSR, relire les données en CSR, puis faire le suivi enseignant et étudiant jusqu’à la clôture. Vérifier les mêmes compteurs dans les deux interfaces.
3. Tester les trois rôles, les accès croisés, les JWT manquants, expirés et révoqués, le CSRF, les deux cookies dans le même navigateur et les deux ordres de déconnexion. Exécuter `mvnw.cmd clean verify` et les tests JavaScript après intégration et après nettoyage. Adam vérifie la persistance MariaDB après redémarrage.
