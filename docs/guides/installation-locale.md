# Installation locale — Afra et Khaled

Le backend commun est une application Spring Boot Maven, Java 17, avec un serveur Tomcat embarqué et MariaDB. Les tests courants utilisent H2 en mémoire. Cette procédure ne nécessite ni Docker, ni Apache, ni PHP, ni serveur frontend séparé.

## 1. Java et sources

Installer un JDK 17 ou 21, Git et un éditeur/IDE Java. Vérifier dans un terminal PowerShell :

```powershell
java -version
git --version
git clone https://github.com/adambsr/gestion-stages.git
cd gestion-stages
.\mvnw.cmd -version
.\mvnw.cmd clean verify
```

Le premier build télécharge Maven et les dépendances. Sous Linux/macOS, remplacer `.\mvnw.cmd` par `./mvnw`. Attendre le commit commun Jalon 5 validé dans main avant de créer sa branche web. Le build H2 n'exige pas MariaDB, ni mot de passe initial.

## 2. Installer et démarrer MariaDB

Choisir MariaDB Community Server 10.11 pour Windows (MSI) sur le [site officiel](https://mariadb.com/downloads/). Suivre les étapes de l'[installation MSI](https://mariadb.com/docs/server/server-management/install-and-upgrade-mariadb/installing-mariadb/binary-packages/installing-mariadb-msi-packages-on-windows), installer une instance/service local sur le port 3306 et choisir un mot de passe administrateur du serveur. Démarrer le service depuis Services Windows si nécessaire.

Si XAMPP fournit déjà une version compatible MariaDB, ouvrir son panneau de contrôle et démarrer seulement le service nommé MySQL. Vérifier la version réelle : sur le poste d'Adam, le binaire XAMPP est MariaDB 10.11.16. Si une autre instance utilise déjà 3306, conserver cette installation et configurer le port réel dans DB_PORT, ou utiliser un port libre pour la nouvelle instance. Ne pas écraser les données des TP.

Ouvrir le client MariaDB (si nécessaire, utiliser le chemin complet vers mysql.exe de XAMPP) :

```powershell
mariadb -h 127.0.0.1 -P 3306 -u root -p
```

L'invite demande le mot de passe du serveur. Dans le client SQL :

```sql
SELECT VERSION(), @@port;
CREATE DATABASE gestion_stages CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE USER 'gestion_stages_app'@'localhost' IDENTIFIED BY '<mot-de-passe-prive>';
GRANT ALL PRIVILEGES ON gestion_stages.* TO 'gestion_stages_app'@'localhost';
```

Ces trois ordres sont destinés à une installation neuve. Si la base ou le compte existe, vérifier leurs paramètres et droits, conserver les données et utiliser leur mot de passe existant. Remplacer le placeholder dans le client SQL, sans conserver la valeur dans un fichier du dépôt. Le compte root sert seulement à administrer MariaDB. L'application utilise le compte dédié.

## 3. Démarrer le backend

Depuis le dépôt, définir les variables dans le terminal de lancement. Le mot de passe DB doit correspondre à celui créé en SQL. Utiliser une adresse et un mot de passe d'administrateur applicatif choisis localement (8 caractères minimum, 72 octets UTF-8 maximum).

```powershell
$env:DB_HOST = "127.0.0.1"
$env:DB_PORT = "3306"
$env:DB_NAME = "gestion_stages"
$env:DB_USER = "gestion_stages_app"
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USER -Message "MariaDB locale").GetNetworkCredential().Password
$env:ADMIN_EMAIL = "admin@example.test"
$env:ADMIN_PASSWORD = (Get-Credential -UserName $env:ADMIN_EMAIL -Message "Administrateur applicatif").GetNetworkCredential().Password
$cleCsrLocale = New-Object byte[] 32
$generateurCsr = [Security.Cryptography.RandomNumberGenerator]::Create()
$generateurCsr.GetBytes($cleCsrLocale)
$generateurCsr.Dispose()
$env:GESTION_STAGES_CSR_CLE = [Convert]::ToBase64String($cleCsrLocale)
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local" "-Dspring-boot.run.arguments=--server.address=127.0.0.1 --gestion-stages.csr.http-local=true"
```

En SSR, ouvrir [la connexion administrateur](http://127.0.0.1:8080/login). Pour le CSR, ouvrir [sa connexion dédiée](http://127.0.0.1:8080/csr/connexion.html) avec un compte administrateur, enseignant ou étudiant.

Arrêter avec Ctrl+C. Au redémarrage, Hibernate conserve les données et l'initialiseur ne modifie pas un administrateur existant. ADMIN_EMAIL et ADMIN_PASSWORD ne sont requis que si aucun ADMIN n'existe. Fermer le terminal pour libérer les variables. Le Wrapper ne charge pas automatiquement les fichiers .env.

## 4. Données fictives de développement

Pour travailler sur les vrais services avant la livraison de l'administration SSR, créer une seconde base explicitement réservée à la démonstration :

```sql
CREATE DATABASE gestion_stages_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE USER 'gestion_stages_demo'@'localhost' IDENTIFIED BY '<autre-mot-de-passe-prive>';
GRANT ALL PRIVILEGES ON gestion_stages_demo.* TO 'gestion_stages_demo'@'localhost';
```

Reprendre les variables précédentes, changer DB_NAME et DB_USER en gestion_stages_demo, puis saisir le mot de passe DB de ce compte et le mot de passe des quatre profils fictifs.

```powershell
$env:DB_NAME = "gestion_stages_demo"
$env:DB_USER = "gestion_stages_demo"
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USER -Message "MariaDB demo").GetNetworkCredential().Password
$env:DEMO_PASSWORD = (Get-Credential -UserName "demo" -Message "Mot de passe des profils fictifs").GetNetworkCredential().Password
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local,demo" "-Dspring-boot.run.arguments=--server.address=127.0.0.1 --gestion-stages.csr.http-local=true"
```

Les comptes sont créés via le vrai métier, BCrypt compris. Le scénario fournit deux étudiants, deux enseignants, une entreprise, deux stages en cours distincts et un stage historique terminé. Le stage courant d'Amine possède deux révisions de la première étape, une réunion, une recommandation et un livrable.

| E-mail fictif | Rôle | Stage |
|---|---|---|
| etudiant.demo@example.test | ETUDIANT | Application de suivi et Projet historique |
| etudiante.demo@example.test | ETUDIANT | Gestion documentaire |
| enseignant.demo@example.test | ENSEIGNANT | Application de suivi et Projet historique |
| enseignant2.demo@example.test | ENSEIGNANT | Gestion documentaire |

Le mot de passe est celui fourni par DEMO_PASSWORD. Les identifiants numériques sont générés par la base. Consulter les listes métier pour obtenir les valeurs réelles, sans supposer qu'un stage a l'identifiant 1.

Le profil demo n'initialise qu'une base dédiée vide après création de son administrateur. Redémarrer avec local,demo ou avec local seul conserve les données. Ne pas activer demo sur une base de travail existante. Pour une nouvelle recette destructive, préparer une base dédiée avec Adam plutôt que supprimer une base contenant du travail.

## 5. Dépannage

| Symptôme | Vérification |
|---|---|
| Java ou Wrapper indisponible | JDK installé, JAVA_HOME/PATH et terminal actualisé. |
| Port 3306 occupé | Utiliser le serveur compatible déjà en fonctionnement ou configurer le port réel. |
| Access denied MariaDB | DB_USER, DB_PASSWORD et droits de la base ; ne pas utiliser root dans Spring. |
| Unknown database | Créer la base exacte, vérifier DB_NAME. |
| Initialisation administrateur impossible | Variables ADMIN_* valides sur la première exécution, absence d'e-mail déjà attribué à un autre compte. |
| Port 8080 occupé | Arrêter son autre instance ou utiliser `--server.port=8081` via `-Dspring-boot.run.arguments=--server.port=8081`. |
| Démarrage refusé pour la clé CSR | Renseigner `GESTION_STAGES_CSR_CLE` dans le terminal de lancement. |
| 401 API | Se reconnecter. |
| 403 API | Vérifier le rôle, le périmètre du stage ou le jeton CSRF selon le code. |

Les tests courants restent autonomes sur H2. La recette native exhaustive et Docker sont des tâches d'Adam.
