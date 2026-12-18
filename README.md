# GestionStages — socle commun

Mini-projet IIT du cours Architectures logicielles évoluées — Framework Spring.
Jalon 1 sur `setup/contrat-socle` depuis le commit documentaire `1c9c935`.

Le contrat V1 est approuvé selon la confirmation communiquée par Adam. Le socle fournit le démarrage Spring Boot, les dépendances, les packages et les déclarations métier communes. Les fonctionnalités et l'authentification métier seront intégrées aux jalons suivants.

## Compiler et tester sans Docker

Installer un JDK 17 ou 21. Le premier lancement nécessite un accès Internet pour récupérer Maven et les dépendances. Le Wrapper remplace une installation Maven globale. Depuis ce dossier, dans PowerShell, exécuter les commandes suivantes.

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

Sous Linux ou macOS, utiliser `./mvnw`. Si le droit d'exécution manque dans une copie d'archive, utiliser `sh ./mvnw clean verify`.

Les tests activent automatiquement `test` avec H2 en mémoire. Afra peut compiler et tester sans serveur MariaDB, conteneur, identifiant local ni variable d'environnement. Java cible 17, Spring Boot 3.3.13 et Maven 3.9.16 sont alignés sur les TP. Le parent Boot gère les versions des dépendances, sauf le Layout Dialect 3.4.0.

## Contenu livré

- Classe `GestionStagesApplication` et configuration commune avec `open-in-view=false`.
- Interface `StageMetierI` avec ses 41 opérations, 20 records DTO, 5 enums et 4 exceptions métier.
- Packages réservés aux couches suivantes avec documentation de package et dossiers de ressources conservés par `.gitkeep`.
- Profil local MariaDB et configuration H2 réservée aux tests.
- Test du contexte Spring et de la connexion H2, plus tests de stabilité des erreurs de validation.

Les [contrats](Repartition_et_Contrat_SpringBoot.md) et [AGENTS.md](AGENTS.md) fixent les responsabilités. Voir les [résultats et la provenance](docs/tests/socle.md).

## Lancement local ultérieur

Le profil `local` utilise `DB_HOST` (localhost par défaut), `DB_PORT` (3306), `DB_NAME` (gestion_stages), `DB_USER` et `DB_PASSWORD`. Voir l'[installation MariaDB native](docs/architecture.md#installation-locale), puis lancer `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`.

H2 possède une portée Maven `test` et ne fait pas partie du JAR applicatif. Le profil `test` décrit ici est chargé pendant les tests. Les pages et endpoints fonctionnels ainsi que la sécurité du contrat ne sont pas encore implémentés. Spring Security conserve son auto-configuration standard. Les identifiants fictifs des tests sont réservés aux tests.

## Initializr et Wrapper

Le squelette a été téléchargé depuis [Spring Initializr](https://start.spring.io/) avec Maven, Java 17, Jar et les métadonnées `tn.iit:gestion-stages`. Son catalogue ne proposait plus Boot 3.3.13. La procédure de repli approuvée a été appliquée au squelette 4.2.1 minimal, puis le POM a été aligné sur les TP Boot 3.3.13 et le Wrapper sur Maven 3.9.16 avant compilation.

Le script Windows généré a reçu une correction ciblée pour accepter un répertoire Maven sans cible de lien symbolique. Aucun paramètre Maven propre au poste d'Adam n'est versionné.
