# Proposition de contrat — Authentification JWT du CSR

**Statut** — Proposition pour une PR de contrat dédiée. Validation attendue d’Afra Kout, d’Ahmed Adam Boussarsar et de Khaled Cherif avant modification des [contrats HTTP](../contrat-http.md), [SSR](../contrat-ssr.md) et [Security](../security.md).

Un [prototype local facultatif](tests/rest.md#recette-navigateur) permet d’essayer les endpoints CSR avec le contrat V1 intact. Il conserve les clés et révocations dans le processus, alors que les décisions de sécurité et de persistance pour une intégration commune restent soumises à revue.

## Déploiement et parcours

GestionStages reste une seule application Maven et Spring Boot, servie sur une seule origine. Elle sert l’administration Thymeleaf, l’API JSON et les ressources HTML, CSS et JavaScript du CSR. Les deux interfaces partagent les comptes, les données et `StageMetierI`. Le CSR reprend le HTML et le CSS d’Afra. JavaScript charge et affiche les données avec `fetch` et le DOM.

| Parcours | Entrée | Authentification |
|---|---|---|
| Administration SSR | `/login`, puis `/admin/stages` | Session Spring Security `JSESSIONID`, formulaire et CSRF SSR. |
| Enseignant et étudiant CSR | `/csr/connexion.html`, puis `/csr/enseignant.html` ou `/csr/etudiant.html` selon le rôle | JWT en cookie HTTP sécurisé. Le CSR n’utilise pas de session d’authentification serveur. |

Proposition de navigation soumise à Afra — présenter sur la connexion SSR un accès au formulaire CSR et utiliser son HTML/CSS comme référence pour le nouveau formulaire. Le formulaire SSR authentifie le parcours administrateur. Les pages CSR protégées redirigent vers leur propre connexion si le JWT manque ou a expiré. Un JWT valide de l’autre rôle vaut `403` sur une page réservée. Le formulaire et les seuls fichiers statiques requis avant authentification sont publics.

## Contrat HTTP proposé

| Méthode et chemin | Accès et comportement | Réponse |
|---|---|---|
| `GET /api/auth/csr/csrf` | Accessible avant la connexion. Délivre le jeton CSRF adapté à l’état anonyme ou au JWT valide. | `200` JSON `{ "headerName": "X-CSRF-TOKEN", "token": "…" }`, avec `Cache-Control: no-store`. |
| `POST /api/auth/csr/login` | Reçoit `{ "email": "…", "motDePasse": "…" }` en JSON et le jeton CSRF. Authentifie via les comptes existants et BCrypt. Autorise les comptes actifs ENSEIGNANT et ETUDIANT. | `200` JSON `{ "role": "ENSEIGNANT" }` ou `{ "role": "ETUDIANT" }`, avec `Set-Cookie` et `Cache-Control: no-store`. Identifiants inconnus, erronés ou compte non admissible donnent le même `401 NON_AUTHENTIFIE`. |
| `POST /api/auth/csr/logout` | JWT valide et CSRF requis. Révoque son identifiant jusqu’à expiration et efface les cookies CSR. | `204` sans corps, avec `Cache-Control: no-store`. |
| `/api/stages` et `/api/stages/**` | JWT en cookie obligatoire. Les POST, PUT et DELETE exigent aussi le jeton CSRF. | Mêmes chemins, DTO, statuts et contrôles métier que dans le contrat HTTP V1. |

`GET /api/session` reste disponible dans le parcours avec session pour préserver le contrat de ses consommateurs existants. Le CSR utilise les endpoints ci-dessus. Les requêtes `fetch` sont de même origine. Après la connexion CSR, le client recharge le jeton CSRF et choisit la page de destination dans une liste fixe selon le rôle reçu.

Les erreurs API conservent les champs `status`, `code`, `message` et `champs`. Pour les routes de suivi, un JWT absent, expiré, révoqué ou invalide donne `401 NON_AUTHENTIFIE`, y compris sur une mutation avant contrôle CSRF. Un JWT valide et un CSRF absent ou invalide donnent `403 CSRF_INVALIDE`. Un utilisateur authentifié hors de son périmètre reçoit `403 ACCES_INTERDIT`. Le client affiche les messages en texte et demande une nouvelle soumission après un refus CSRF.

## Décisions techniques soumises à revue

- **Chaînes Spring Security.** La chaîne CSR cible l’authentification CSR, ses pages et les routes de suivi. Elle ne charge ni ne crée de `HttpSession`, même si une session SSR existe dans le navigateur. La chaîne SSR conserve la session, son CSRF et sa déconnexion. Adam valide leurs matchers, leur ordre et la navigation d’accueil.
- **JWT.** Utiliser les composants JWT de Spring Security compatibles avec le POM et une clé de signature fournie par l’environnement. Vérifier signature, algorithme configuré, émetteur, audience et expiration. Utiliser l’identifiant stable du compte comme sujet et un identifiant de jeton distinct pour la révocation. Relire le compte actif et son rôle à chaque requête et produire le type de principal reconnu par `ActeurCourant`. Les accès au stage restent déterminés par le métier.
- **Cookie.** Cookie JWT dédié avec `HttpOnly`, `SameSite=Lax`, `Secure` sous HTTPS et sans attribut `Domain`. Sa durée suit l’expiration du JWT. Valeur proposée pour la démonstration — 15 minutes, puis nouvelle connexion. Conserver la valeur du JWT dans le cookie uniquement. Autoriser un mode HTTP réservé à la boucle locale pour le développement si nécessaire.
- **CSRF et déconnexion.** Garder un mécanisme CSRF CSR distinct, sans session. La connexion exige un jeton pré-authentification, renouvelé après succès. Les mutations et la déconnexion exigent un jeton lié au JWT courant. Le navigateur reçoit le jeton CSRF par JSON et l’envoie dans l’en-tête prévu. Adam valide l’intégration de ces contrôles et le stockage persistant minimal des identifiants révoqués, avec suppression des entrées expirées. Une révocation CSR laisse la session SSR active.

Références — [MDN, attributs des cookies](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Set-Cookie) et [OWASP, protection CSRF](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html).

## Répartition et recette

| Responsable | Validation ou modification après accord |
|---|---|
| Afra | Confirmer les transitions entre les deux formulaires, les libellés et les ressources HTML/CSS à partager. Valider la non-régression de l’administration SSR. |
| Adam | Valider le changement de contrat, la dépendance JWT, les deux chaînes de sécurité, la configuration de la clé, le principal et la persistance de la révocation. |
| Khaled | Valider les endpoints d’authentification CSR et leurs DTO, adapter les tests REST, puis implémenter les pages statiques en reprenant l’interface d’Afra. |

1. Tester l’isolation des modes. `JSESSIONID` seul donne `401` sur l’API de suivi. Un JWT seul ne permet pas d’ouvrir l’administration. Aucune requête CSR ne crée de `JSESSIONID`.
2. Tester les jetons manquants, expirés, altérés ou révoqués, les comptes désactivés, le mauvais rôle, le CSRF à la connexion et sur les mutations, ainsi que la réaffectation d’un stage.
3. Rejouer les tests REST sur H2 et exécuter `clean verify`. En démo MariaDB, créer et affecter le stage en SSR, faire le suivi en CSR, puis vérifier la clôture et les deux déconnexions indépendantes.
