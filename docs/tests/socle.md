# Vérification du socle — Jalon 1

Vérification du 18 décembre 2026 sur `setup/contrat-socle`, Windows, Oracle JDK 21.0.10 et Maven Wrapper 3.9.16. Le compilateur utilise `--release 17`.

## Génération et périmètre

Spring Initializr a fourni un squelette Maven avec Java 17, Jar, group `tn.iit`, artifact `gestion-stages`, nom `GestionStages` et package `tn.iit.gestionstages`. Le catalogue proposait uniquement Boot 4.x. Le squelette minimal 4.2.1 a été adapté à 3.3.13 conformément au repli approuvé et aux POM des TP.

SHA-256 de l'archive reçue avant adaptation et nettoyage Maven.

```text
1AA7813D0D38E7F90CCA9145F1C1713ED41627BF5107DBA132913AAB1C7530BA
```

Le Wrapper reste en version 3.3.4. La distribution passe de 3.10.2 à 3.9.16. Le script Windows vérifie désormais l'existence de `DirectoryInfo.Target` avant de l'indexer. Le script généré échouait sur un dossier Maven sans lien symbolique.

Les 26 déclarations interface/DTO/enum sont reprises des extraits Java du contrat approuvé, chacune dans son fichier. Les erreurs métier exposent le message et, pour la validation, une copie immuable des erreurs de champs. Les autres couches contiennent seulement leur documentation de package.

## Résultats constatés

Commande exécutée depuis la racine du projet.

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

| Vérification | Résultat |
|---|---|
| Version du Wrapper | Maven 3.9.16 |
| Compilation | 44 fichiers Java, cible release 17 |
| Compilation des tests | 2 classes |
| `GestionStagesApplicationTests` | 1 test réussi |
| `ValidationMetierExceptionTest` | 2 tests réussis |
| Bilan Surefire | 3 exécutés, 0 échec, 0 erreur, 0 ignoré |
| Packaging | `target/gestion-stages-0.0.1-SNAPSHOT.jar` produit |

Le test du contexte vérifie le profil `test`, la connexion réelle à H2 en mémoire, `create-drop`, `open-in-view=false`, l'initialisation de l'EntityManagerFactory, l'absence d'entités et l'absence de bean implémentant le métier. Les deux autres tests vérifient la conservation des erreurs après modification de la map d'origine, l'impossibilité d'altérer la map retournée et le cas sans champ.

Les rapports Surefire locaux sont sous `target/surefire-reports/`, exclus de Git. Les dépendances ont été résolues via Maven Central. Le contexte ne requiert aucun serveur, conteneur ou secret. Un avertissement de chargement dynamique de l'agent Byte Buddy apparaît sous JDK 21, sans échec.

Le contrôle du JAR confirme le bytecode Java 17 (version 61), la présence du pilote MariaDB et l'absence de H2 et des intégrations Docker. Les 26 déclarations sont identiques à celles du contrat approuvé.

## Limites

Les postes d'Afra et de Khaled et l'exécution sous JDK 17 lui-même n'ont pas été testés. La compilation produit du bytecode compatible Java 17. La sécurité reste l'auto-configuration Spring Boot. Les règles, entités, contrôleurs, interfaces et tests fonctionnels relèvent des jalons suivants.
