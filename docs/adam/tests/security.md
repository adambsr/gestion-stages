# Résultats du Jalon 4 — Spring Security Stateful

Vérification du 18 décembre 2026 sur `feature/spring-security`, depuis `41b36af`. Windows, Oracle JDK 21.0.10, compilation release 17, Maven Wrapper 3.9.16, Spring Boot 3.3.13 et Spring Security 6.3.10. Aucune dépendance ajoutée.

## Suite complète

La commande `mvnw.cmd --batch-mode --no-transfer-progress test` a réussi : 263 cas au total, 262 réussis, un ignoré, aucun échec ni erreur. Les 182 cas réussis du Jalon 3 sont conservés ; 80 cas Security sont ajoutés.

Vérification finale depuis GestionStages :

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

**BUILD SUCCESS**, 263 cas : 262 réussis, un ignoré, aucun échec ni erreur. Le JAR `target/gestion-stages-0.0.1-SNAPSHOT.jar` a été produit. Le journal local est `.jalon4-verification.log`, exclu de Git. Les rapports détaillés se trouvent sous `target/surefire-reports/`.

| Classe | Réussis | Ignorés |
|---|---:|---:|
| GestionStagesApplicationTests | 1 | 0 |
| StageMetierTest | 134 | 0 |
| ConcurrenceMetierTest | 8 | 0 |
| ValidationMetierExceptionTest | 2 | 0 |
| MetierMapperTest | 4 | 0 |
| PersistanceRepositoryTest | 33 | 0 |
| AuthentificationSecurityTest | 65 | 0 |
| InitialisationAdministrateurSecurityTest | 15 | 0 |
| MariaDbPersistenceTest | 0 | 1 |
| **Total** | **262** | **1** |

Les nombres comprennent les invocations paramétrées. Les premières exécutions ont corrigé deux usages de l'API MockMvc dans les tests : le dispatch ERROR est défini via RequestPostProcessor, et la racine / ne sert pas de servletPath. Aucun défaut de production n'a été constaté dans ces essais.

## Authentification et autorisations — 65 cas

AuthentificationSecurityTest utilise SpringBootTest, AutoConfigureMockMvc, le fournisseur DAO, le vrai encodeur BCrypt, les vrais repositories et H2 isolée. Les scénarios HTTP n'utilisent ni WithMockUser ni le helper csrf() pour leur authentification et leurs jetons. Les fixtures sont créées puis le contexte de préparation est effacé avant les requêtes.

- Connexions réelles ADMIN, ENSEIGNANT, ETUDIANT, destinations après login et navigation racine.
- Identifiant stable et ComptePrincipal conservés dans la session ; password du principal et credentials effacés.
- E-mail normalisé, recherche sans casse, espaces du mot de passe conservés.
- Échecs génériques pour compte absent, mot de passe incorrect et compte inactif.
- Matrice de 24 combinaisons rôle/route : administration, les deux pages CSR, assets connectés et API de stages.
- Navigation /admin, unicité de la chaîne, du UserDetailsService et de l'encodeur.
- Redirections des pages anonymes, absence de saved request et refus de HTTP Basic.
- JSON de session conforme, toutes les clés attendues, jeton et headerName, no-store, absence de données sensibles.
- API anonyme en JSON avec Accept JSON ou HTML ; mutations anonymes 401, avec ou sans jeton.
- POST, PUT et DELETE authentifiés : refus des jetons absents, incorrects ou provenant d'une autre session ; succès avec le jeton réel de /api/session et aucune exécution de sonde en cas de refus.
- CSRF du formulaire de login et des formulaires SSR, renouvellement de l'identifiant et rejet du jeton d'avant connexion.
- GET /logout refusé sans déconnexion ; POST sans CSRF refusé ; POST valide invalide session, contexte et cookie.
- Compte désactivé, supprimé ou rôle modifié : 401 API ou redirection SSR ; refus d'une mutation avant même le contrôle CSRF.
- Principal incompatible en session refusé et effacé.
- E-mail modifié sans invalider l'identité ou la session.
- Sessions réellement authentifiées utilisées pour appeler le métier : propriété d'un stage, refus d'un étudiant étranger, réaffectation et retrait immédiat des droits de l'ancien encadrant.
- Interception PreAuthorize sur la navigation, rendu login/403 et messages génériques.
- Déploiement sous un chemin de contexte : classification API et redirections correctes.

Les routes d'administration, de pages CSR et de mutation utilisées comme sondes existent uniquement dans une TestConfiguration des sources de test. Elles n'implémentent aucune règle métier et ne figurent pas dans l'application livrée. Les droits de propriété sont vérifiés avec StageMetierI réel, sans ajouter le futur advice REST de Khaled.

## Initialisation — 15 cas

InitialisationAdministrateurSecurityTest active explicitement l'initialiseur sur une base H2 distincte avec un e-mail et un mot de passe fictifs.

- Exécution réelle au démarrage via le proxy transactionnel, création d'un seul ADMIN actif, e-mail normalisé et hash BCrypt vérifié.
- Requêtes existsByRole et absence d'autres rôles.
- Administrateur déjà présent : aucun secret requis ni remplacé, compte conservé même inactif.
- Dix configurations invalides : valeurs absentes, e-mail vide/invalide/trop long, mot de passe absent/vide/blanc/trop court ou dépassant 72 octets UTF-8.
- E-mail d'un compte étudiant déjà présent : aucune promotion ni modification de son hash.
- Limite de 72 octets avec caractères accentués et espaces conservés.
- Rollback explicite avec TransactionTemplate et le vrai proxy d'initialisation : annulation de l'ensemble des modifications.

## Périmètre et limites

La comparaison avec `41b36af` confirme que StageMetierImpl, les 30 fichiers Java partagés, les trois contrats, les 11 entités, ComptePrincipal, ActeurCourant, EncodageConfig et le POM sont inchangés. `git diff --check` ne signale aucune erreur. HEAD reste `41b36af` sur `feature/spring-security`.

Le JAR contient la configuration Security en bytecode 61 (Java 17), les deux templates minimaux et le pilote MariaDB. Il ne contient ni H2 ni les sondes des tests. L'exécution a utilisé JDK 21.0.10 ; le lancement sous JDK 17 et sur les postes des collègues n'a pas été réalisé dans cette session.

Les tests utilisent uniquement H2 et des secrets fictifs, sans serveur MariaDB ni Docker. Le parcours Maven reste utilisable par Afra. Les identifiants de test ne constituent pas un compte applicatif par défaut.

La simulation servlet est MockMvc ; le lancement complet sur serveur MariaDB natif, les attributs effectifs des cookies du conteneur et l'expiration après une durée réelle restent à vérifier au Jalon 5. Les tests vérifient les sessions, l'invalidation, la fixation et les cookies de suppression avec les objets servlet de test, sans prétendre à une recette navigateur ou HTTPS.

Le test natif MariaDB reste ignoré par défaut et reporté au Jalon 5. Les refus MVC/métier des futurs endpoints REST et les parcours complets d'administration/CSR seront vérifiés avec leurs couches web. Les destinations après login peuvent donner 404 tant que ces pages ne sont pas livrées.

Les violations SQL attendues de la suite de persistance et de concurrence ne sont pas des échecs. Spring signale également que l'AuthenticationProvider explicite remplace sa sélection automatique du UserDetailsService ; le fournisseur déclaré utilise bien CompteUserDetailsService et l'encodeur BCrypt, comme le prouvent les connexions réelles.

Aucun commit, push, merge ni travail du Jalon 5 effectué.
