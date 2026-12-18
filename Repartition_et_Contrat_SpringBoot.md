# Gestion des stages et du suivi des étudiants

**Guide de répartition et de validation V1**  
IIT — Université Nord Américaine Privée · Architectures logicielles évoluées, Framework Spring · Mohamed Zayani

**État — Contrats approuvés, Jalon 2 autorisé.** Adam a confirmé dans cette session que la documentation et les contrats sont approuvés, puis a demandé le socle commun sur `setup/contrat-socle`. Le socle a été fusionné dans main. Adam a ensuite approuvé le plan de persistance sur feature/metier-persistance. L'autorisation actuelle couvre le Jalon 2, sans commit, push, fusion ou démarrage du métier. Les cases et positions individuelles ci-dessous conservent la trace de la grille de revue initiale, sans créer de signatures attribuées aux collègues. Le périmètre métier et les interfaces V1 restent inchangés. Les [résultats du socle](docs/tests/socle.md) documentent sa vérification.

## Lecture et validation

| Document | Questions à trancher en revue | Responsable de mise à jour |
|---|---|---|
| [Contrat métier](docs/contrat-metier.md) | Les opérations, données, droits, validations, états et erreurs couvrent-ils les trois parcours ? | Adam |
| [Contrat SSR](docs/contrat-ssr.md) | Les formulaires, routes, attributs et redirections sont-ils utilisables par Afra ? | Afra |
| [Contrat HTTP et CSR](docs/contrat-http.md) | Les DTO, exemples, statuts et règles de session suffisent-ils à Khaled ? | Khaled |
| [Architecture et installation](docs/architecture.md) | Le socle, les associations, les profils et les tests respectent-ils les TP et les postes des trois membres ? | Adam |
| [Consignes du dépôt](AGENTS.md) | Les propriétaires, commandes, règles de PR et livrables sont-ils clairs ? | Adam avec l'équipe |

### Décisions de la séance de planification

Adam a retenu un nouveau dépôt sous `GestionStages/`, un seul stage non terminé par étudiant, un encadrant courant par stage et le maintien des anciens stages. L'administrateur démarre le stage après affectation. Trois étapes sont créées automatiquement. Les révisions restent consultables. L'encadrant valide la version examinée. La dernière validation termine le stage. Une réaffectation transfère les accès dès la requête suivante et conserve les auteurs.

### Liste de contrôle avant le socle

- [ ] Accepter les trois responsabilités nominatives, le partage des parcours et le périmètre d'édition.
- [ ] Vérifier les signatures, types, validations et erreurs Java, y compris la distinction entre compte et profil.
- [ ] Confirmer les cardinalités, suppressions, statistiques, historique et autorisations.
- [ ] Accepter les libellés et l'ordre obligatoire des trois étapes, les révisions et la clôture.
- [ ] Relire les routes SSR, les formulaires et les noms des attributs du modèle.
- [ ] Relire les routes REST, les DTO et les exemples JSON de succès et d'échec.
- [ ] Confirmer la session commune, la protection CSRF et le contrôle d'accès dans le service.
- [ ] Valider les versions, packages, POM cible et profils. Vérifier les JDK et la solution locale sans conteneur pour Afra.
- [ ] Valider le processus Git, le plan de tests et les contributions au rapport et à la vidéo. Adam assure seul Docker.

Consigner un accord explicite pour la même révision des documents. Une case non renseignée ne vaut pas accord.

| Membre | Décision sur la V1 | Date ou référence de la revue |
|---|---|---|
| Afra Kout | En attente | — |
| Khaled Cherif | En attente | — |
| Ahmed Adam Boussarsar | Choix de planification confirmés, revue des documents à consigner | — |

## Ce que demande le cours

Les pages 1 et 2 de l'énoncé imposent une application Spring Boot modulaire avec Spring MVC, Thymeleaf, Spring Data JPA, REST et une interface CSR. La page 3 répartit le travail par couche et demande les DTO. Les pages 3 et 4 donnent le plan du rapport et les livrables. Les notes rendent prioritaire l'interface métier commune et complètent la conception par l'état, l'historique et les transitions.

| Exigences fonctionnelles de la page 2 | Parcours proposé | Preuve de recette |
|---|---|---|
| Administrateur — gérer les étudiants, enseignants et entreprises | CRUD SSR | Créer, consulter, modifier et tester les suppressions autorisées ou refusées. |
| Administrateur — affecter un enseignant à un étudiant | Affectation SSR sur le stage de l'étudiant | Vérifier le nouvel encadrant dans les deux interfaces. |
| Administrateur — consulter stages et statistiques | Liste, détail et statistiques SSR | Comparer les totaux aux stages créés, affectés et terminés. |
| Enseignant — consulter les étudiants affectés et gérer les réunions | Liste et réunions en CSR | Vérifier le filtrage, puis créer, modifier et supprimer une réunion. |
| Enseignant — ajouter observations et recommandations, valider les étapes | Suivi CSR | Produire les deux types de retour et valider chaque dernière version. |
| Étudiant — consulter son stage et déclarer son avancement | Détail et étapes en CSR | Lire le stage, soumettre et réviser tout en conservant les versions. |
| Étudiant — déposer des informations ou liens et consulter les observations | Livrables et retours en CSR | Déposer une description seule puis un lien seul et lire les retours. |

Le partage administration SSR et suivi CSR est un choix d'équipe. Les deux approches réutilisent le même métier pour le détail, l'état et l'historique. Si le professeur demande un parcours supplémentaire dans les deux interfaces, ajouter seulement l'adaptation web correspondante.

La gestion des comptes et la création des stages rendent les parcours utilisables. Le PDF exige la validation des étapes. La clôture automatique répond à l'exemple de validation du stage dans les notes. La V1 exclut téléversement de fichiers, notifications, messagerie, gestion de soutenances, notation, comptes d'entreprise, microservices et client externe JWT.

## Répartition nominative

| Membre | Développement et tests | Rapport et démonstration |
|---|---|---|
| **Afra Kout — étudiante 1** | MVC, connexion et navigation, formulaires, templates, layout, administration et tests MockMvc SSR | Découpage physique SSR, classes de présentation, séquence de création et affectation, captures et résultats SSR |
| **Khaled Cherif — étudiant 2** | REST, DTO HTTP et mapping, pages et appels JS, gestion des erreurs, tests API et navigateur | Découpage physique CSR, classes REST, séquence déclaration-validation, endpoints et résultats API |
| **Ahmed Adam Boussarsar — étudiant 3** | Initializr, Maven, métier, entités, repositories, transactions, sécurité, profils, tests JPA et intégration, coordination des PR et déploiement | Découpage logique, diagrammes de paquetages, classes métier et persistance, états, déploiement, tests globaux et Docker |

**Afra utilise Maven, H2 et MariaDB native. Adam prend seul en charge l'intégralité des tâches Docker**, y compris les installations, images, builds, paramètres, Compose, tests de conteneurs, déploiement et preuves correspondantes. Khaled fournit la représentation du client pour le schéma physique. Adam finalise le diagramme global de déploiement.

## Jalons et ordre des PR

| Jalon | Travaux et dépendances | Critère de sortie |
|---|---|---|
| 0. Contrat | Les trois membres examinent les documents et règlent les écarts. | Accord consigné sur une même V1. |
| 1. Socle | Après autorisation du jalon, Adam prépare `setup/contrat-socle` avec Initializr, Wrapper, packages, déclarations Java et profil test. Préserver la documentation. | Un commit de référence validé à trois, compilation et démarrage du contexte sur H2. Aucun faux service de production. |
| 2. Persistance | Adam réalise entités, relations, contraintes, repositories et mapping de lecture. Afra et Khaled attendent le backend réel. | Suite H2 réussie et résultats documentés. Vérification MariaDB facultative reportable au Jalon 5. |
| 3. Métier | Après autorisation séparée, Adam réalise les services, règles, transactions et historique à partir du modèle persistant. | Services réels testés, contrat partagé préservé. |
| 4. Sécurité | Après autorisation séparée, Adam intègre session, identités et autorisations sur les services réels. | Authentification et contrôles d'accès testés. |
| 5. Infrastructure de base | Adam vérifie MariaDB native et la procédure locale complète sans Docker. | Backend prêt pour les postes de l'équipe et vérifications natives documentées. |
| 6. Couches web et intégration | Afra développe SSR et Khaled REST/CSR sur les services réels. Tests isolés possibles avec doubles de test. | Trois parcours intégrés avec les mêmes données. |
| 7. Livraison | Recette, rapport et vidéo. Adam seul effectue Docker et les contrôles de déploiement. | Sources, rapport et vidéo prêts, persistance après redémarrage vérifiée. |

Créer le dépôt GitHub `gestion-stages` séparément des TP lors du jalon autorisé. Initialiser une branche cible minimale côté GitHub, protéger `main` et fusionner la première PR de socle en un commit commun. Partir de ce commit sur `feature/metier-persistance`, `feature/ssr` et `feature/rest-csr`. Adam coordonne ensuite `feature/security` et `feature/docker-integration`. De petites branches par tâche sont possibles.

Pas de push direct sur `main` ni de force-push partagé. Une PR décrit le besoin, les fichiers concernés, les tests et leurs résultats. Revue par un autre membre et vérification Maven avant fusion de code. Conserver les contributions de chaque auteur. Coordonner les changements de fichiers partagés avec leur propriétaire.

Pour faire évoluer le contrat, ouvrir d'abord une PR dédiée avec exemple et impact sur Java, web, données et tests. Obtenir l'accord des trois membres. Actualiser les documents concernés, les déclarations, puis les consommateurs et tests de manière coordonnée. Synchroniser les branches avant de reprendre. Ne jamais créer une seconde implémentation pour contourner un désaccord.

## Recette de référence

Utiliser des données fictives, un administrateur, deux enseignants et deux étudiants. Conserver un deuxième stage pour les contrôles d'accès et de ressources imbriquées.

1. L'administrateur crée les référentiels et le stage. Vérifier `PLANIFIE`, les trois étapes et l'absence d'encadrant. Refuser un second stage non terminé et un démarrage sans affectation.
2. Affecter le premier encadrant et démarrer. L'étudiant retrouve son stage et l'enseignant retrouve l'étudiant. Chacun ne voit que son périmètre.
3. L'étudiant soumet une déclaration et un livrable. L'enseignant organise une réunion, rédige une observation et une recommandation. Vérifier le rendu côté étudiant.
4. L'étudiant dépose une révision. Refuser la validation de l'ancienne déclaration avec 409, puis valider la nouvelle après relecture. Vérifier la conservation des deux versions.
5. L'administrateur réaffecte le stage. Tester l'ancienne session de l'encadrant dès la requête suivante. Le nouvel encadrant retrouve les auteurs et décisions historiques.
6. Compléter les deux autres étapes. Vérifier la clôture automatique, les statistiques, l'historique et le refus de toute écriture de suivi ultérieure. Un nouveau stage de cet étudiant devient possible.
7. Adam vérifie la conservation des données après redémarrage du déploiement et documente le résultat.

### Vérifications complémentaires

- **Adam** — unicité des e-mails et matricules, hachage et activation, dates inversées, relations et suppressions, enchaînement des étapes, lien invalide, rollback de l'historique et mutations concurrentes. Tester aussi le métier directement, sans contrôleur.
- **Afra** — listes vides, attributs du modèle, conversion de dates et d'identifiants, retour sur erreur sans perte des champs autorisés, redirections, rôles, CSRF et déconnexion, en local sans Docker.
- **Khaled** — formats JSON, tableaux vides, succès 200/201/204, erreurs 400/401/403/404/409, session expirée, CSRF et mise à jour du DOM. Vérifier qu'une réunion d'un autre stage donne 404 même si les deux stages sont accessibles.
- **Ensemble** — vérifier qu'aucune réponse, capture, trace ou historique ne révèle de secret. Distinguer les résultats réellement exécutés de la liste de tests prévus.

## Rapport et vidéo

Cible de 18 pages hors annexes. Chaque diagramme doit être légendé et accompagné d'un commentaire sur ce qu'il représente et la raison du choix. Le titre du PDF indique S1 et son pied de page S2. Confirmer le semestre avant d'imprimer la couverture.

| Partie officielle | Pages | Contribution attendue |
|---|---:|---|
| 1. Introduction et cahier des charges | 2 | Les trois — contexte, acteurs, objectifs et exigences fonctionnelles et non fonctionnelles. |
| 2. Architecture logicielle | 3 | Adam explique les couches. Afra et Khaled décrivent les échanges physiques de leurs interfaces et justifient les choix. |
| 3. Conception UML | 6 | Paquetages, classes par couche, déploiement, états et les deux séquences recommandées par le professeur, répartis ci-dessus. |
| 4. Réalisation technique | 3 | Parcours SSR, endpoints et DTO, persistance, sécurité, validation et erreurs. |
| 5. Collaboration et intégration | 1 | Contributions, branches, PR et résolutions de conflits réellement rencontrés. |
| 6. Tests et déploiement | 3 | Stratégie, résultats, installation, Docker et conclusion commune. |

Livrer les sources, le rapport et la vidéo. Garder des preuves identifiables par membre — commits, PR, tests, diagrammes et captures. Pour une vidéo indicative de 8 à 10 minutes, Adam présente l'architecture, Afra crée et affecte un stage, Khaled montre les deux parcours CSR, Afra vérifie les statistiques et Adam démontre les tests et la persistance. Conclure à trois.
