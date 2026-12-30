# Gestion des stages et du suivi des étudiants

**IIT — Architectures logicielles évoluées : Framework Spring — S1 2026–2027**  
**Équipe :** Afra Kout (SSR), Khaled Cherif (REST/CSR), Ahmed Adam Boussarsar (métier, persistance et intégration)  
**Enseignant :** Mohamed Zayani

> Brouillon de remise en Markdown. Les douze figures rendues sont dans [figures](figures/), avec leurs [sources UML](../uml/README.md). La génération d'un PDF est exclue de cette intervention à la demande d'Adam ; l'équipe vérifiera le format académique lors de la remise.

## 1. Introduction et cahier des charges

Un établissement doit suivre les stages de ses étudiants, les entreprises d'accueil, les enseignants encadrants et l'avancement des travaux. Le projet répond à l'énoncé du mini-projet Spring Boot, qui impose une application modulaire, une interface rendue par le serveur, une interface rendue par le client sur une API REST, une persistance relationnelle, une collaboration à trois et un déploiement Docker.

L'administrateur gère les étudiants, enseignants et entreprises, affecte un encadrant et consulte les stages et statistiques. L'enseignant retrouve ses étudiants, organise les réunions, publie observations et recommandations et valide les étapes. L'étudiant consulte son stage, déclare son avancement, dépose des livrables et lit les retours. Ces opérations constituent les critères de conformité fonctionnelle de la [matrice de recette](recette-jalon7.md).

Les exigences non fonctionnelles sont la séparation des responsabilités, la cohérence des deux interfaces, la protection des données et des comptes, la traçabilité des décisions, la validation des entrées, la conservation des données après redémarrage et la reproductibilité des tests. La V1 utilise un JAR Spring Boot et une base commune. Elle n'introduit ni microservices, ni téléversement de fichiers, ni notifications, ni notation de soutenance. Un livrable est représenté par une description ou un lien.

Les règles métier précisent l'énoncé. Un étudiant peut avoir plusieurs stages historiques, mais un seul stage non terminé. Un stage commence planifié, reçoit un encadrant, puis l'administrateur le démarre. Trois étapes ordonnées sont créées dès la création. L'étudiant peut réviser une déclaration sans effacer les versions antérieures. L'enseignant valide l'identifiant de la dernière version qu'il a effectivement consultée. La troisième validation clôture le stage ; la réaffectation retire immédiatement les droits de l'ancien encadrant tout en conservant l'auteur des événements passés.

## 2. Architecture logicielle

L'application suit une architecture en couches. Les contrôleurs SSR et REST adaptent les entrées au contrat `StageMetierI`. Une seule implémentation `StageMetierImpl` applique les droits, validations, transactions et transitions. Les repositories Spring Data JPA assurent la persistance des entités dans MariaDB. Les réponses web sont des vues ou DTO, jamais des entités exposées directement. Cette organisation permet aux deux interfaces d'afficher les mêmes données et d'appliquer les mêmes règles sans duplications.

**Figure 1 — Diagramme de paquetages :** [source](../uml/metier-persistance/paquetages.mmd). Les dépendances convergent des deux couches web vers le métier, puis vers JPA. Cette direction limite l'impact d'un changement d'interface sur les règles de suivi.

Le SSR utilise Spring MVC et Thymeleaf. Les contrôleurs préparent un modèle, puis un layout commun assemble navigation, contenu et pied de page. Les formulaires ont une validation serveur, des erreurs réaffichées et une redirection après succès. Le CSR reçoit des pages statiques et modules JavaScript. `fetch` échange des DTO JSON avec `/api/**`, puis le navigateur actualise les éléments concernés dans le DOM. Les styles réellement partagés sont sous `static/commun`.

**Figures 2 et 3 — Découpages physiques SSR et CSR :** [SSR](../uml/ssr/decoupage-physique.mmd) et [CSR](../uml/rest-csr/decoupage-physique.mmd). Le premier place le rendu HTML côté serveur ; le second place la construction dynamique dans le navigateur. Tous deux utilisent le même service et la même base, ce qui explique la parité d'administration.

Le déploiement comporte trois tiers physiques : navigateur, application Spring Boot/Tomcat et MariaDB. Compose démarre `db` avec un contrôle de santé avant `app`. Le port de MariaDB reste interne au réseau Compose ; le port HTTP de démonstration est publié sur la boucle locale. Un volume nommé conserve les données et les identifiants des JWT révoqués lorsque les conteneurs sont recréés.

**Figures 4 et 5 — Déploiement global et CSR :** [global](../uml/metier-persistance/deploiement.mmd) et [CSR](../uml/rest-csr/deploiement.mmd). Le volume est attaché à la base, pas à l'application ; le JAR reste remplaçable sans perdre les comptes ou l'historique.

## 3. Conception UML

Le modèle persistant sépare compte, profils, entreprise, stage, étapes, déclarations, réunions, observations, livrables et historique. Un compte correspond au rôle administrateur, enseignant ou étudiant ; l'entreprise n'a pas de compte. Les associations entre un stage, son étudiant, son entreprise et son encadrant rendent explicites les droits d'accès. Les événements d'historique conservent les auteurs et les changements d'état. Une table distincte conserve l'identifiant et la date d'expiration des JWT révoqués.

**Figure 6 — Classes persistantes :** [source](../uml/metier-persistance/classes-persistance.mmd). Les clés étrangères des enfants et les contraintes du service évitent les suppressions en cascade accidentelles et protègent l'historique.

**Figure 7 — Classes métier :** [source](../uml/metier-persistance/classes-metier.mmd). Le diagramme montre les opérations décisives de `StageMetierI` et les dépendances de l'implémentation transactionnelle. Les contrôleurs n'accèdent pas aux repositories.

**Figures 8 et 9 — Classes des présentations :** [SSR](../uml/ssr/classes-presentation.mmd) et [REST/CSR](../uml/rest-csr/classes-presentation.mmd). Les formulaires Thymeleaf et les DTO HTTP sont adaptés séparément. Le filtre JWT, le dépôt CSRF et les contrôleurs REST relèvent du parcours CSR ; la session appartient au SSR.

**Figure 10 — États et transitions :** [source](../uml/metier-persistance/etats-stage.mmd). Le démarrage exige une affectation. Le stage ne passe à `TERMINE` qu'à la validation de la troisième étape. Les déclarations et révisions maintiennent l'étape soumise jusqu'à une validation admise.

**Figure 11 — Séquence SSR :** [création et affectation](../uml/ssr/sequence-creation-affectation.mmd). Le formulaire et son CSRF traversent Spring Security avant le contrôleur MVC ; les entrées sont validées avant l'appel métier et le succès suit le motif POST–Redirect–GET.

**Figure 12 — Séquence CSR :** [déclaration et validation](../uml/rest-csr/sequence-declaration-validation.mmd). Le client envoie son JWT en cookie et le CSRF en en-tête, le service contrôle la version et les droits, puis répond avec un DTO. Un conflit 409 conduit à une relecture volontaire plutôt qu'à une répétition automatique de l'écriture.

## 4. Réalisation technique

Le projet cible Java 17, Spring Boot 3.3.13, Spring MVC, Thymeleaf Layout Dialect, Spring Data JPA, Validation Jakarta, Spring Security, MariaDB 10.11 et H2 réservé aux tests. Maven Wrapper 3.9.16 rend la construction reproductible. Le client CSR emploie les modules JavaScript natifs et l'API `fetch`, sans framework supplémentaire. Dockerfile construit le JAR dans une image JDK 17 puis l'exécute dans une image JRE 17.

Les routes SSR `/admin/**` réalisent les listes, formulaires, détails, affectations, démarrages, historiques et statistiques. Les routes REST `/api/admin/**` offrent les opérations équivalentes en JSON. `/api/stages/**` sert le suivi des enseignants et étudiants : consultation, réunions, observations, livrables, déclarations et validation. Les codes 200, 201 et 204 distinguent lecture/modification, création et suppression. Les erreurs JSON partagent `status`, `code`, `message` et `champs`, notamment validation 400, absence d'authentification 401, interdiction ou CSRF 403, introuvable 404 et conflit 409.

Les mots de passe sont hachés avec BCrypt. Le SSR réserve `/login`, `/logout` et `/admin/**` aux sessions administrateur, avec CSRF de formulaire et rotation de session à la connexion. Le CSR utilise sa propre connexion `/api/auth/csr/login`, un JWT de quinze minutes signé avec une clé Base64 fournie par l'environnement, un cookie `HttpOnly` et un CSRF distinct. Le serveur vérifie signature, émetteur, audience, expiration, rôle et activité courante du compte à chaque requête. La déconnexion CSR révoque l'identifiant du JWT dans MariaDB jusqu'à expiration ; elle ne ferme pas la session SSR. Un mode HTTP est réservé à la boucle locale de démonstration, tandis que HTTPS est requis hors de ce mode.

Les contrôles d'accès au stage résident aussi dans le métier, au-delà des règles des routes. Une réunion d'un autre stage, une déclaration d'autrui ou un ancien encadrant sont refusés. Les transactions garantissent que la déclaration, la validation et leur historique restent cohérents en cas d'échec. Les listes vides sont des tableaux JSON et des états vides explicites dans les pages. Le client place les données utilisateur dans `textContent` et n'ouvre que les liens de livrable HTTP(S).

## 5. Collaboration et intégration

Afra a livré les contrôleurs MVC, formulaires, templates, layout et tests SSR sur `feature/ssr`, fusionnée dans `main`. Khaled a livré les contrôleurs REST, DTO, client CSR, tests et diagrammes CSR. Adam a construit le socle métier et JPA, la sécurité commune, les profils, les tests de persistance et le déploiement ; il coordonne la branche d'intégration `feature/csr-admin-parity`. Les commits et PR du dépôt sont les preuves nominatives de cette répartition. Le rapport final doit citer uniquement les conflits réellement rencontrés et leurs résolutions, à partir des PR et de leur revue ; aucun conflit fictif n'est ajouté ici.

Le passage d'une session commune à deux chaînes indépendantes et l'ajout de l'administration CSR ont changé le contrat V1. Les documents de proposition portent la nouvelle interface, les contrôles de sécurité et les règles de parité. Le code est intégré sur la branche courante ; l'accord formel des trois membres sur la même révision est encore à enregistrer avant fusion. L'intégration préserve l'implémentation unique de `StageMetierI` et l'historique des contributions.

## 6. Tests, déploiement et conclusion

Les tests H2 couvrent les services, repositories, validation, concurrence, SSR, REST et Security. Le 30 décembre 2026, `mvnw.cmd clean verify` a produit le JAR avec **382 réussites, 77 cas MariaDB opt-in ignorés, aucun échec ni erreur**. Les trois tests Node 24.19.0 ont réussi. La recette HTTP Jalon 7 sur une instance Compose séparée a enchaîné les trois rôles, la création du stage, les versions, le conflit de validation, la réaffectation, la clôture, les statistiques SSR/CSR et les déconnexions indépendantes. Les détails et réserves sont dans la [matrice de recette](recette-jalon7.md).

Le projet Compose de test a utilisé un autre nom, le port 18082, un fichier d'environnement privé ignoré et son propre volume. Le stage terminé et l'historique ont été relus après redémarrage de `app` puis recréation de `app` et `db`. Les agrégats ciblés de stage terminé et de révocation étaient conservés, et un JWT révoqué a encore reçu 401 après redémarrage. L'instance déjà utilisée sur 8081 et tous ses volumes sont restés intacts. La suite MariaDB native a réussi 257 tests sur une nouvelle instance locale et le seul schéma `gestion_stages_persistence_test`, après une vérification stricte du catalogue et des privilèges. Les 12 UML ont été rendus et 17 contrôles navigateur ont vérifié les pages SSR/CSR sur bureau et mobile.

L'application démontre la séparation des couches demandée par le cours et la cohérence de deux modes de rendu sur une même base. La livraison reste conditionnée à la réussite documentée de tous les contrôles finaux, au rendu et à la pagination du rapport, à la vidéo à trois et à la revue du contrat par l'équipe.
