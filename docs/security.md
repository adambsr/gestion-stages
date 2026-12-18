# Jalon 4 — Authentification Stateful

Réalisé sur `feature/spring-security`, à partir de `41b36af` (Jalon 3 fusionné). Le projet conserve Spring Boot 3.3.13, Spring Security 6.3.10, Java cible 17 et toutes les dépendances du socle. Aucune modification des contrats métier, SSR ou HTTP, des types Java partagés, des entités ni des contrôles de StageMetierImpl.

## Organisation et références du cours

Le TP `jpa-spring-boot-ServiceWeb-REST-Security-Partie-01-Stateful` fournit le modèle : authentification en base, formulaire Thymeleaf, session serveur, SecurityFilterChain et restrictions de rôle. Sa configuration JDBC et ses tables users/roles sont adaptées au modèle Compte existant au moyen de UserDetailsService. Les API lambda actuelles et l'activation de la sécurité des méthodes suivent les conventions des TP avancés.

Le contrat approuvé impose BCrypt et CSRF : les choix de démonstration NoOpPasswordEncoder et csrf.disable() du TP ne sont donc pas repris. Aucun JWT, second mécanisme de connexion, dépendance ou contrôle métier déplacé dans un contrôleur.

## Authentification et session

`CompteUserDetailsService` est un service en transaction de lecture. Il nettoie l'e-mail, le normalise avec Locale.ROOT, recherche sans distinction de casse et produit le ComptePrincipal existant. Le principal contient le compteId stable, le rôle sous forme ROLE_* et l'activation.

Le DaoAuthenticationProvider utilise ce service et l'unique PasswordEncoder BCrypt d'EncodageConfig. Le mot de passe saisi conserve ses espaces. Après authentification, Spring efface les credentials et le hash du principal stocké en session. Les comptes inconnus, inactifs et les mots de passe erronés donnent tous la redirection /login?error et le même message.

Une seule SecurityFilterChain partage l'authentification entre SSR et CSR/REST. La session est créée si nécessaire, son identifiant est renouvelé à la connexion et aucune requête refusée n'est sauvegardée pour être rejouée après connexion. Les destinations sont fixes par rôle.

La configuration applicative fixe une expiration après 30 minutes d'inactivité, HttpOnly et SameSite=Lax pour le cookie de session. Le lancement HTTP local reste possible ; Secure n'est pas forcé en l'absence de HTTPS. La vérification de la configuration HTTPS de déploiement reste au jalon prévu. HTTP Basic et remember-me ne sont pas activés.

### Contrôle des sessions existantes

CompteActifFilter est construit uniquement dans la chaîne Spring Security, après le chargement du contexte et avant le contrôle CSRF. Il n'est pas un second filtre servlet déclaré comme bean.

À chaque requête authentifiée hors /login, le compte est relu par identifiant. Compte absent, inactif, principal incompatible ou autorités différentes du rôle en base : session invalidée, contexte effacé, cookie JSESSIONID supprimé. L'API retourne alors 401 ; une page protégée redirige vers /login. La page publique de connexion reste accessible. Une modification d'e-mail seule conserve l'identité et la session.

Une réaffectation de stage conserve la session de l'ancien encadrant. Ses droits sur ce stage disparaissent dans le métier à l'appel suivant ; aucune liste d'affectations n'est conservée dans le principal. ActeurCourant et les contrôles métier demeurent inchangés.

## Routes et refus

| Route | Contrôle |
|---|---|
| GET /login, POST /login | Publics ; POST protégé par CSRF. |
| /admin et /admin/** | ADMIN. |
| /csr/enseignant.html | ENSEIGNANT. |
| /csr/etudiant.html | ETUDIANT. |
| Autres ressources /csr/** | Authentification. |
| /api/session | Les trois rôles. |
| /api/stages et /api/stages/** | ENSEIGNANT ou ETUDIANT ; droits détaillés dans le métier. |
| Autres requêtes | Authentification. |

Les dispatches ERROR du conteneur sont autorisés pour laisser Spring Boot rendre les erreurs. Les répertoires statiques ne sont pas rendus publics globalement. La page de connexion minimale ne dépend d'aucun asset externe.

EnableMethodSecurity est actif. Les méthodes de navigation authentifiée et de session portent PreAuthorize. Les 41 méthodes métier conservent leurs validations impératives et leurs exceptions ; leur contrat ne dépend pas des annotations HTTP.

GestionErreursSecurite traite AuthenticationEntryPoint et AccessDeniedHandler, y compris les refus CSRF. Le chemin /api/** détermine JSON, quel que soit Accept.

| Situation | API | SSR |
|---|---|---|
| Absence de session ou session invalidée | 401 NON_AUTHENTIFIE | Redirection /login. |
| Rôle insuffisant | 403 ACCES_INTERDIT | 403, rendu error/403 par Spring Boot. |
| CSRF manquant ou incorrect avec session authentifiée | 403 CSRF_INVALIDE | 403. |
| Mutation API anonyme, même sans CSRF | 401 NON_AUTHENTIFIE | Le refus CSRF d'un formulaire reste 403. |

Le JSON possède exactement status, code, message et champs (objet vide). Les messages sont génériques, sans entité, hash ni trace interne. Les réponses JSON de sécurité ne sont pas mises en cache. La traduction des exceptions MVC et métier des futurs contrôleurs REST reste à Khaled.

## Interface minimale et coordination

Les éléments suivants ont été autorisés pour le Jalon 4. Afra reprendra leur présentation et Khaled leur intégration au client, sans recréer une deuxième connexion.

| Requête | Fonctionnement |
|---|---|
| GET /login | AccueilController retourne login ; messages param.error et param.logout. |
| POST /login | Traitement Spring Security, username = e-mail, password et _csrf. |
| GET / | consulterMonCompte(), puis destination fixe selon le rôle. |
| GET /admin | ADMIN, redirection /admin/stages. |
| GET /api/session | consulterMonCompte() et jeton CSRF de la requête, Cache-Control: no-store. |
| POST /logout | CSRF, invalidation de session, nettoyage contexte/cookie, puis /login?logout. |
| GET /logout | Refus ; aucune déconnexion par GET. |

RoleAuthenticationSuccessHandler partage la même table de destinations avec la racine : ADMIN vers /admin/stages, ENSEIGNANT vers /csr/enseignant.html, ETUDIANT vers /csr/etudiant.html. Les redirections respectent un éventuel chemin de contexte. Aucun paramètre utilisateur ne fournit une destination.

La page login.html est fonctionnelle et sans mise en forme métier. error/403.html affiche uniquement un refus générique. Il n'y a aucun contrôleur CRUD, template d'administration, page CSR ni script métier. Les destinations métier ne seront servies qu'au jalon des couches web ; une connexion réussie peut donc actuellement aboutir à une 404 sur sa destination.

### CSRF côté Afra

Conserver les formulaires POST avec th:action. L'intégration Thymeleaf insère automatiquement le champ _csrf ; ne pas ajouter un second champ concurrent. Le mot de passe n'est jamais prérempli. Les futurs formulaires de déconnexion utilisent aussi POST et _csrf.

### Session côté Khaled

GET /api/session renvoie exactement :

```json
{
  "id": 8,
  "email": "enseignant@example.test",
  "role": "ENSEIGNANT",
  "csrf": {"headerName": "X-CSRF-TOKEN", "token": "exemple-non-utilisable"}
}
```

SessionResponse et son record imbriqué CsrfResponse appartiennent aux DTO de réponse HTTP. Aucun type métier partagé n'a changé.

Après connexion, charger cette réponse avec credentials: "same-origin". Conserver le jeton en mémoire et envoyer l'en-tête indiqué pour POST, PUT et DELETE. La déconnexion soumet un formulaire POST /logout avec _csrf pour suivre normalement la redirection.

Le jeton provient de l'attribut de requête Spring Security. HttpSessionCsrfTokenRepository et le handler XOR par défaut assurent sa conservation et son masquage. Les tokens masqués peuvent varier entre lectures sans rendre les précédents invalides au sein d'une même session. La connexion renouvelle le secret sous-jacent : charger un nouveau jeton après authentification. Ne pas utiliser de cookie CSRF lisible en JavaScript, de stockage persistant ou de nouvelle tentative automatique d'une mutation refusée.

## Premier administrateur

InitialisationAdministrateur est un ApplicationRunner transactionnel. La seule extension de repository est existsByRole(Role), sans évolution du schéma.

S'il existe déjà un ADMIN, l'initialiseur ne modifie aucun compte, n'exige plus de variables et ne réinitialise aucun mot de passe, même si cet administrateur est inactif. La récupération administrative manuelle n'est pas un mécanisme de réinitialisation au démarrage.

Sinon, fournir ADMIN_EMAIL et ADMIN_PASSWORD dans l'environnement. L'e-mail est normalisé et validé. Le mot de passe doit être non blanc, compter au moins huit caractères et ne pas dépasser 72 octets UTF-8 ; ses espaces sont préservés. Un unique compte actif ADMIN est enregistré avec BCrypt dans la transaction.

Valeurs absentes ou invalides, ou e-mail déjà utilisé par un autre rôle : le démarrage échoue avec un message de configuration générique. Aucun compte n'est promu ou remplacé. Aucun secret ou hash n'est journalisé par l'initialiseur.

La propriété gestion-stages.admin.initialisation-active vaut true par défaut. Les ressources communes de test la désactivent afin que Maven ne dépende d'aucun secret de poste. Les tests dédiés réactivent explicitement l'initialisation avec des valeurs fictives isolées. Les anciennes propriétés spring.security.user.* de test ont été retirées.

## Vérification et étapes suivantes

Voir les [résultats Security](tests/security.md). Maven et H2 suffisent pour compiler et tester, sans Docker ni MariaDB native. Les consignes de lancement local et les invites masquées restent dans l'[architecture](architecture.md#installation-locale).

Le Jalon 5 vérifie MariaDB native et le lancement complet sans conteneur. Les couches web restent au jalon d'Afra et Khaled. Aucun commit, push, fusion ou travail du jalon suivant n'est inclus dans cette livraison.
