# Sécurité intégrée — session SSR et JWT CSR

Le Jalon 4 initial a été réalisé sur `feature/spring-security`, à partir de `41b36af`. La branche d'intégration a ensuite ajouté `spring-security-oauth2-jose`, les chaînes SSR/CSR distinctes et l'entité de révocation. Le contrat métier et les contrôles de `StageMetierImpl` restent communs aux deux interfaces.

## Chaînes et identité commune

La branche locale `feature/csr-admin-parity` assemble les deux chaînes du [contrat de parité](khaled/contrat-parite-ssr-csr.md). La configuration commune fournit le fournisseur DAO et BCrypt. Chaque chaîne relit l’identité stable du compte. Le métier conserve le contrôle de l’accès au stage et de l’appartenance des ressources imbriquées.

| Interface | Entrées | Authentification |
|---|---|---|
| Administration SSR | `/login`, `/logout`, `/admin/**`, `/api/session` | Session administrateur, CSRF de session, rotation d’identifiant à la connexion et invalidation à la déconnexion |
| CSR | `/csr/**`, `/api/auth/csr/**`, `/api/admin/**`, `/api/stages/**` | JWT en cookie HttpOnly de 15 minutes, CSRF CSR, aucune session HTTP |

Le client CSR récupère uniquement son jeton CSRF via JSON. L’application conserve en base l’identifiant et l’expiration des JWT révoqués. Elle purge les entrées expirées lors d’une révocation et vérifie l’expiration de chaque JWT à la lecture. La clé de signature est fournie par `GESTION_STAGES_CSR_CLE` sous forme Base64. Utiliser HTTPS. Pour le développement HTTP local, définir explicitement `--server.address=127.0.0.1 --gestion-stages.csr.http-local=true`.

## Premier administrateur

InitialisationAdministrateur est un ApplicationRunner transactionnel. La seule extension de repository est existsByRole(Role), sans évolution du schéma.

S'il existe déjà un ADMIN, l'initialiseur ne modifie aucun compte, n'exige plus de variables et ne réinitialise aucun mot de passe, même si cet administrateur est inactif. La récupération administrative manuelle n'est pas un mécanisme de réinitialisation au démarrage.

Sinon, fournir ADMIN_EMAIL et ADMIN_PASSWORD dans l'environnement. L'e-mail est normalisé et validé. Le mot de passe doit être non blanc, compter au moins huit caractères et ne pas dépasser 72 octets UTF-8 ; ses espaces sont préservés. Un unique compte actif ADMIN est enregistré avec BCrypt dans la transaction.

Valeurs absentes ou invalides, ou e-mail déjà utilisé par un autre rôle : le démarrage échoue avec un message de configuration générique. Aucun compte n'est promu ou remplacé. Aucun secret ou hash n'est journalisé par l'initialiseur.

La propriété gestion-stages.admin.initialisation-active vaut true par défaut. Les ressources communes de test la désactivent afin que Maven ne dépende d'aucun secret de poste. Les tests dédiés réactivent explicitement l'initialisation avec des valeurs fictives isolées. Les anciennes propriétés spring.security.user.* de test ont été retirées.

## Vérification et étapes suivantes

Voir les [résultats Security](adam/tests/security.md). Maven et H2 suffisent pour compiler et tester, sans Docker ni MariaDB native. Les consignes de lancement local et les invites masquées restent dans l'[architecture](architecture.md#installation-locale).

Les [résultats du Jalon 5](adam/tests/integration.md) sont historiques. La [recette finale](rapport/recette-jalon7.md) réunit les couches web, les contrôles des deux chaînes et la persistance du suivi et des révocations.
