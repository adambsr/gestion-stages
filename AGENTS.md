# Gestion des stages et du suivi des étudiants

Mini-projet IIT du cours *Architectures logicielles évoluées — Framework Spring*, Mohamed Zayani. Ces consignes couvrent tout le dépôt `GestionStages/`. Conserver les TP et les documents de cours à l'extérieur.

## Avant toute intervention

1. Lire le [guide de répartition et de validation](Repartition_et_Contrat_SpringBoot.md). Les contrats V1 métier et SSR sont la base de référence. La parité SSR/CSR et le JWT sont implémentés sur `feature/csr-admin-parity`, mais leur revue formelle à trois n'est pas consignée ; elle bloque la fusion. Respecter la procédure d'évolution des contrats.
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

## Commandes de la livraison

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
node --test src/test/js/csr-api.test.mjs
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Respecter ces suffixes de tests. Les tests Maven activent `test` sur H2 sans service externe. Ne jamais utiliser les bases des TP. Adam vérifie aussi les contraintes et la persistance sur MariaDB. Garder les secrets hors du dépôt et des journaux.

## Historique et recette finale

Les Jalons 0 à 5 sont terminés, vérifiés et intégrés à `main`. Adam a achevé le développement initial du backend, avec le socle Maven, la persistance, les 41 opérations métier, Spring Security et l'infrastructure MariaDB/Docker. Voir les [résultats d'intégration](docs/adam/tests/integration.md). Adam reste responsable de la maintenance du backend, de l'intégration commune et du déploiement.

Le Jalon 6 a livré les couches web en utilisant `StageMetierI`. Le Jalon 7 vérifie les trois rôles, la parité d'administration, la sécurité des deux chaînes, MariaDB native, Docker isolé, les diagrammes et les livrables. Le [dossier de recette](docs/rapport/recette-jalon7.md) sert de registre des preuves et des blocages. Les doubles restent réservés aux tests isolés.

- Le SSR d'Afra, développé sur `feature/ssr`, est intégré à `main` ; son [guide](docs/guides/afra-ssr.md) et son [contrat](docs/contrat-ssr.md) restent les références de ce parcours.
- Le REST/CSR de Khaled est intégré sur la branche de parité ; son [guide historique](docs/guides/khaled-rest-csr.md), le [contrat HTTP](docs/contrat-http.md) et le [contrat de parité en revue](docs/khaled/contrat-parite-ssr-csr.md) couvrent ce parcours.
- Les deux parcours appliquent le [contrat métier commun](docs/contrat-metier.md) et le [guide d'installation locale](docs/guides/installation-locale.md).

Les consignes de ce fichier, le guide d'équipe, les trois contrats, l'architecture et la sécurité commune décrivent la livraison. Les guides de développement et les documents d'Adam dans [docs/adam](docs/adam/) conservent les décisions et résultats historiques. Le [dossier Jalon 7](docs/rapport/recette-jalon7.md) fait foi pour les résultats d'intégration actuels.

## Contrat, Git et validation

- Les branches historiques et les PR conservent l'attribution des contributions. Adam coordonne la revue de `feature/csr-admin-parity` et les petites corrections d'intégration.
- Protéger `main`. Aucun push direct, force-push partagé ou refactoring sans rapport. Faire de petites PR avec périmètre, tests exécutés, résultats et revue d'un autre membre. Avant fusion de code, exécuter `clean verify`.
- Avant de changer une signature, un type, une route, un champ, un droit ou une transition, proposer une PR de contrat dédiée. Décrire l'impact, obtenir l'accord des trois membres et coordonner les fichiers de chaque propriétaire. Mettre à jour documents, déclarations, consommateurs, tests et UML concernés. Conserver une branche stable compilable.
- Pour chaque modification, vérifier le parcours nominal et les échecs pertinents, y compris CSRF, accès croisés, concurrence et rollback. Ne déclarer que les résultats réellement constatés.
- La recette couvre les trois acteurs et la persistance après redémarrage par Adam. Livrer les sources, un rapport de 15 à 20 pages hors annexes et une vidéo à trois. Commenter chaque diagramme et justifier les choix. Prévoir paquetages, classes par couche, déploiement, états-transitions et les deux séquences SSR/CSR. Conserver les contributions de chacun et les preuves de recette.
