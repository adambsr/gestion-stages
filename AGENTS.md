# Gestion des stages et du suivi des étudiants

Mini-projet IIT du cours *Architectures logicielles évoluées — Framework Spring*, Mohamed Zayani. Ces consignes couvrent tout le dépôt `GestionStages/`. Conserver les TP et les documents de cours à l'extérieur.

## Avant toute intervention

1. Lire le [guide de répartition et de validation](Repartition_et_Contrat_SpringBoot.md). Les contrats V1 sont approuvés et les Jalons 0 à 5 sont terminés, vérifiés et intégrés à `main`. Respecter le périmètre du Jalon 6 autorisé ci-dessous et la procédure d'évolution des contrats.
2. Appliquer, par ordre de priorité, l'énoncé `Projet Spring Boot.pdf` (p. 1–4), les précisions du professeur dans `Notes Projet Zayeni.txt`, les contrats approuvés et les conventions des TP. Les sources de cours sont dans le dossier parent sur le poste de référence. En cas de contradiction, signaler l'écart et corriger le contrat avant le code.
3. Lire le [contrat métier](docs/contrat-metier.md) et le contrat de l'interface concernée, [SSR](docs/contrat-ssr.md) ou [HTTP/CSR](docs/contrat-http.md). Consulter l'[architecture](docs/architecture.md) pour le modèle et les profils, et le [guide Security](docs/security.md) pour la connexion, les sessions et CSRF.
4. Examiner les modifications en cours et préserver le travail de chacun. Ne jamais réinitialiser, écraser, reformater ou déplacer les fichiers d'un collègue sans coordination.

## Responsabilités et dépendances

Une application Maven, package `tn.iit.gestionstages`, deux interfaces et une base commune.

| Responsable | Propriété |
|---|---|
| Afra Kout, SSR | `web.ssr`, formulaires, templates, layout, navigation, connexion, `messages.properties`, `static/ssr` et tests MVC. Coordonner `static/commun` avec Khaled. |
| Khaled Cherif, REST/CSR | `web.rest`, DTO HTTP, mapping, gestion des erreurs REST, `static/csr`, appels JS, tests et documentation de l'API. |
| Ahmed Adam Boussarsar, intégration | Maven, `model`, `repository`, `metier`, `security`, `config`, schéma, profils, tests métier/JPA/Security/intégration, documentation commune et déploiement. |

**Adam seul s'occupe de Docker.** Ne confier à Afra aucune installation, configuration, image, construction, commande Compose, vérification de conteneur ou tâche de déploiement. Maintenir son parcours Maven avec MariaDB native et ses tests autonomes H2.

- Les contrôleurs dépendent par constructeur de `StageMetierI`. Ils adaptent les formulaires, modèles ou DTO HTTP. Aucun accès direct aux repositories, appel entre contrôleurs ou règle métier dupliquée.
- Adam maintient une seule implémentation `@Service StageMetierImpl`. Les doubles restent dans `src/test`. Les signatures métier restent indépendantes de HTTP, MVC, JPA et de l'interface cliente.
- Noms français sans accents dans les identifiants, classes en PascalCase, méthodes en camelCase. Utiliser Java 17, imports Jakarta, entités classiques, identifiants `Long`, `JpaRepository` et transactions métier. Mapper vers les vues avant la fin de transaction.
- Valider côté serveur. En SSR, placer `BindingResult` juste après le formulaire `@Valid`, réafficher les erreurs et rediriger après succès. En REST, respecter les schémas JSON, statuts et codes communs. Aucune mutation par GET.
- Session Spring Security, BCrypt, CSRF pour formulaires et mutations JS. L'identité provient du principal authentifié. Vérifier le rôle, le compte actif, le droit sur le stage et l'appartenance des enfants dans le métier à chaque requête. Ne jamais exposer entités, secrets, traces internes ou hash.
- Conserver les révisions, les auteurs et l'historique. Valider la déclaration effectivement consultée. Seule la validation de la dernière étape clôture le stage.

## Commandes après livraison du socle

Cible V1 des TP web avancés — Spring Boot 3.3.13, Java 17, Wrapper 3.3.4 avec Maven 3.9.16, MVC, Thymeleaf Layout Dialect 3.4.0, REST JSON, JPA, Validation, Security, MariaDB 10.11 et H2 en test. Le Wrapper et le POM sont livrés. Voir le [guide d'installation locale sans Docker](docs/guides/installation-locale.md).

Depuis la racine, sous PowerShell, après définition des variables locales pour le lancement uniquement. Sous Unix, remplacer `.\mvnw.cmd` par `./mvnw`.

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd test "-Dtest=*SsrTest"
.\mvnw.cmd test "-Dtest=*RestTest"
.\mvnw.cmd test "-Dtest=*MetierTest"
.\mvnw.cmd test "-Dtest=*RepositoryTest"
.\mvnw.cmd test "-Dtest=*SecurityTest"
.\mvnw.cmd test "-Dtest=*IntegrationTest"
.\mvnw.cmd clean verify
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Respecter ces suffixes de tests. Les tests Maven activent `test` sur H2 sans service externe. Ne jamais utiliser les bases des TP. Adam vérifie aussi les contraintes et la persistance sur MariaDB. Garder les secrets hors du dépôt et des journaux.

## Séquence de développement approuvée

Les Jalons 0 à 5 sont terminés, vérifiés et intégrés à `main`. Adam a achevé le développement initial du backend, avec le socle Maven, la persistance, les 41 opérations métier, Spring Security et l'infrastructure MariaDB/Docker. Voir les [résultats d'intégration](docs/adam/tests/integration.md). Adam reste responsable de la maintenance du backend, de l'intégration commune et du déploiement.

**Le Jalon 6 est explicitement autorisé.** Afra et Khaled peuvent commencer et développer indépendamment leurs couches web en utilisant les services réels de `StageMetierI`. Le jeu de données facultatif `local,demo` permet de travailler sur la base dédiée `gestion_stages_demo` avant l'intégration complète des écrans. Les doubles restent réservés aux tests isolés.

- Afra développe SSR sur `feature/ssr`. Suivre son [guide de développement](docs/guides/afra-ssr.md) et le [contrat SSR](docs/contrat-ssr.md).
- Khaled développe REST/CSR sur `feature/rest-csr`. Suivre son [guide de développement](docs/guides/khaled-rest-csr.md) et le [contrat HTTP/CSR](docs/contrat-http.md).
- Les deux membres appliquent le [contrat métier commun](docs/contrat-metier.md) et utilisent le [guide d'installation locale sans Docker](docs/guides/installation-locale.md), qui décrit aussi les données fictives.

Les consignes de ce fichier, le guide d'équipe, les trois contrats, l'architecture, la sécurité commune et les guides de développement constituent la documentation de travail du Jalon 6. Les documents backend achevés d'Adam sont regroupés dans [docs/adam](docs/adam/) : [métier](docs/adam/metier.md), [persistance](docs/adam/persistance.md), [déploiement](docs/adam/deploiement.md) et [preuves de tests](docs/adam/tests/). Ils servent de référence pour le rapport et l'intégration, selon les besoins de chaque membre.

## Contrat, Git et validation

- Le Jalon 5 étant fusionné, Afra et Khaled partent du même commit de `main` validé pour `feature/ssr` et `feature/rest-csr`. Adam coordonne l'intégration. Branches courtes possibles.
- Protéger `main`. Aucun push direct, force-push partagé ou refactoring sans rapport. Faire de petites PR avec périmètre, tests exécutés, résultats et revue d'un autre membre. Avant fusion de code, exécuter `clean verify`.
- Avant de changer une signature, un type, une route, un champ, un droit ou une transition, proposer une PR de contrat dédiée. Décrire l'impact, obtenir l'accord des trois membres et coordonner les fichiers de chaque propriétaire. Mettre à jour documents, déclarations, consommateurs, tests et UML concernés. Conserver une branche stable compilable.
- Pour chaque modification, vérifier le parcours nominal et les échecs pertinents, y compris CSRF, accès croisés, concurrence et rollback. Ne déclarer que les résultats réellement constatés.
- La recette couvre les trois acteurs et la persistance après redémarrage par Adam. Livrer les sources, un rapport de 15 à 20 pages hors annexes et une vidéo à trois. Commenter chaque diagramme et justifier les choix. Prévoir paquetages, classes par couche, déploiement, états-transitions et les deux séquences SSR/CSR. Conserver les contributions de chacun et les preuves de recette.
