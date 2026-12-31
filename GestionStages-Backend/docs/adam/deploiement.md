# Déploiement Docker — Adam

Le Jalon 5 livre le déploiement du backend, conformément à l'énoncé. Les parcours métier web et la recette vidéo à trois seront intégrés après le travail d'Afra et de Khaled.

## Architecture

Deux services Compose, app et db, sur le réseau du projet. Le navigateur accède à Spring Boot sur `http://127.0.0.1:8080`, avec une session pour le SSR et un JWT pour le CSR. Le mode HTTP de démonstration écoute dans le conteneur et Compose publie le port uniquement sur la boucle locale de l’hôte. MariaDB écoute sur le port interne 3306. Le volume nommé mariadb_data conserve les fichiers de données du serveur.

Le [diagramme de déploiement](../uml/metier-persistance/deploiement.mmd) représente les trois tiers physiques et leurs connexions. Les couches métier et persistance restent réunies dans le même JAR. Les sessions HTTP existent dans la mémoire de l'application, et les comptes/stages dans MariaDB.

Le Dockerfile construit le JAR avec le Wrapper et le JDK 17, puis le lance avec un JRE 17 sous un utilisateur non root. Le contexte Docker ne comprend que les sources et les fichiers Maven requis. Le profil docker configure le pilote MariaDB, UTC et le schéma en mode update. MariaDB utilise utf8mb4_bin et un volume persistant.

## Préparer et démarrer

Depuis la racine du dépôt :

```powershell
.\mvnw.cmd clean verify
docker version
docker compose version
Copy-Item .env.example .env
```

Renseigner `DB_PASSWORD`, `MARIADB_ROOT_PASSWORD` et `GESTION_STAGES_CSR_CLE` dans `.env`. Pour une base neuve, renseigner également `ADMIN_EMAIL` et `ADMIN_PASSWORD`. Pour générer une clé, utiliser la commande du [guide d’installation locale](../guides/installation-locale.md#3-démarrer-le-backend) et conserver la même valeur entre les redémarrages. Le premier mot de passe administrateur requiert de 8 caractères à 72 octets UTF-8. Les valeurs contenant un dollar ou des espaces peuvent être écrites entre apostrophes. Les variables déjà définies dans le terminal prennent priorité sur celles du fichier.

DB_USER est le compte de l'application, indépendant du compte root de MariaDB. APP_PORT vaut 8080 par défaut (modifier si occupé). DB_NAME vaut gestion_stages. Le compte root et son mot de passe ne sont transmis qu'au service db. Ne pas versionner .env, ni afficher une configuration Compose interpolée dans un rapport.

```powershell
docker compose config --quiet
docker compose up --build -d
docker compose ps
docker compose logs app
```

Le contrôle de disponibilité healthcheck.sh attend MariaDB et InnoDB. depends_on avec condition service_healthy retarde l'application jusqu'à cette disponibilité. Ouvrir `/login` pour le SSR ou `/csr/connexion.html` pour le CSR sur le port publié.

La recette Docker isolée de la branche de parité a vérifié les deux connexions, la lecture en SSR d’une entreprise créée par le CSR, puis la conservation des données MariaDB et de la révocation du JWT après redémarrage du conteneur `app`.

La première initialisation des fichiers MariaDB peut durer plusieurs minutes sur Docker Desktop. La fenêtre de démarrage du contrôle de santé est de 60 secondes avec 30 tentatives espacées de cinq secondes. Vérifier l'état de db et les journaux avant de relancer app.

La première création du volume initialise la base et l'utilisateur MariaDB. Hibernate crée les tables ; le runner applicatif crée l'administrateur BCrypt s'il manque. Un échec de configuration ADMIN_* sur une base neuve doit arrêter l'application. Corriger la configuration et relancer. Un ADMIN existant est préservé et les variables ADMIN_* deviennent facultatives.

Les variables MARIADB_* ne changent pas les comptes d'une base existante à elles seules. Pour remplacer un mot de passe de base, coordonner son changement via SQL et la configuration, sans supprimer le volume.

## Recette persistante isolée

Adam utilise un nom de projet distinct, par exemple gestion-stages-jalon5-check, un fichier privé différent et la base fictive gestion_stages_demo. Pour créer les fixtures dans le conteneur, utiliser un override privé (ex. .env.compose-demo.yaml) temporaire :

```yaml
services:
  app:
    environment:
      SPRING_PROFILES_ACTIVE: docker,local,demo
      DB_HOST: db
      DB_PORT: "3306"
      DEMO_PASSWORD: ${DEMO_PASSWORD:?DEMO_PASSWORD obligatoire}
```

Le fichier .env de recette doit contenir DB_NAME=gestion_stages_demo et une valeur privée DEMO_PASSWORD, en plus des autres variables. Le profil local accède alors au même service db sur le réseau interne. Aucun port de base n'est ajouté au Compose normal ni à cette recette.

Démarrer une première fois avec la configuration normale (profil docker), puis activer temporairement l'override pour créer le dataset via StageMetierI. Revenir à la configuration normale pour vérifier la persistance. Par exemple, avec le fichier privé .env.recette :

```powershell
docker compose -p gestion-stages-jalon5-check --env-file .env.recette up --build -d
docker compose -p gestion-stages-jalon5-check --env-file .env.recette -f compose.yaml -f .env.compose-demo.yaml up -d
docker compose -p gestion-stages-jalon5-check --env-file .env.recette up -d
```

Attendre la disponibilité de l'application à chaque étape. Les deux profils normaux conservent le schéma. L'override demo initialise seulement une base fictive vide contenant son administrateur.

Le fichier scripts/recette-persistance.sql permet de lire les 11 tables, les statistiques et l'empreinte du hash de compte (sans le hash lui-même). Adam compare le résultat dans des journaux locaux ignorés avant et après les redémarrages. La commande ci-dessous lit la base du conteneur sans publier MariaDB sur l'hôte :

```powershell
Get-Content -Raw scripts/recette-persistance.sql | docker compose -p gestion-stages-jalon5-check --env-file .env.recette exec -T db sh -c 'MYSQL_PWD="$MARIADB_PASSWORD" exec mariadb -u "$MARIADB_USER" "$MARIADB_DATABASE" --batch'
```

Cette lecture contient des données fictives et les empreintes de vérification des comptes : conserver le résultat localement, ne publier que les identifiants fictifs et les résultats utiles.

```powershell
docker compose -p gestion-stages-jalon5-check --env-file .env.recette restart
docker compose -p gestion-stages-jalon5-check --env-file .env.recette down
docker compose -p gestion-stages-jalon5-check --env-file .env.recette up -d
```

Comparer les relevés après restart puis après down/up. Se reconnecter pour vérifier le compte, la session et CSRF. Les JSESSIONID de l'ancienne instance ne subsistent pas après redémarrage, tandis que les données MariaDB restent présentes. Pour la recette des endpoints disponibles, scripts/recette-http.py est un outil optionnel d'Adam utilisant uniquement la bibliothèque standard Python. Fournir ADMIN_EMAIL, ADMIN_PASSWORD et DEMO_PASSWORD dans l'environnement local du terminal, puis lancer `python scripts/recette-http.py --demo --url http://127.0.0.1:8080`.

Pour vérifier un redémarrage sans provisioning, utiliser un second fichier privé reprenant les paramètres DB, `APP_PORT` et la même clé `GESTION_STAGES_CSR_CLE`. Retirer `ADMIN_EMAIL`, `ADMIN_PASSWORD` et `DEMO_PASSWORD` du fichier et du terminal de démarrage. Le script HTTP reçoit ensuite les identifiants de connexion existants uniquement dans l'environnement de son propre processus.

La commande down seule conserve le volume. Ne pas utiliser down -v ni de prune global pour arrêter le projet. Sauvegarder les données avant toute réinitialisation explicitement décidée.

## Limite actuelle

Le login et /api/session sont fonctionnels. Les destinations /admin/stages et /csr/*.html, les endpoints de suivi et la recette navigateur métier complète sont livrés au jalon web. Les données métiers sont vérifiées via StageMetierI et la persistance, pas via des endpoints fictifs de production.

Consulter le [guide Compose actuel](../../../README.md). Pour Afra et Khaled, la procédure de développement sans conteneur reste [l'installation locale](../guides/installation-locale.md).
