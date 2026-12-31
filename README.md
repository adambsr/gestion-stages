# GestionStages SSR et CSR

Un seul backend Spring Boot expose l’API REST et génère les pages SSR avec Thymeleaf. Il utilise une base MariaDB. Nginx sert séparément le frontend CSR en HTML, CSS et JavaScript.

| Application | Sources | Entrée locale |
| --- | --- | --- |
| SSR | Contrôleurs et templates dans `GestionStages-Backend/` | `http://127.0.0.1:8080/login` |
| CSR | Interface dans `GestionStages-CSR-Frontend/`, API dans `GestionStages-Backend/` | `http://127.0.0.1:8081/` |

## Démarrer avec Docker Compose

Depuis le dossier `Projet`, utiliser le fichier `.env` existant ou créer ce fichier à partir de `.env.example`. Renseigner les deux mots de passe MariaDB, l'adresse et le mot de passe de l'administrateur initial, ainsi que `GESTION_STAGES_CSR_CLE`. La clé est une chaîne Base64 issue d'au moins 32 octets aléatoires.

```powershell
docker compose up --build -d --remove-orphans
```

L’option `--remove-orphans` retire les anciens conteneurs Spring du déploiement séparé. Pour démarrer le backend et sa base seuls, utiliser `docker compose up --build -d backend`.

Le service `db` utilise le volume `ssr_data` et le schéma configuré dans `.env`. Au premier démarrage sur un schéma vide, le backend initialise le compte administrateur.

Le navigateur charge les fichiers statiques du CSR depuis Nginx. Les requêtes `/api/` passent par ce même serveur vers le backend, ce qui conserve les cookies et le fonctionnement du CSRF sur la même origine. Seuls les ports des deux interfaces sont publiés sur la boucle locale.

## Vérifier sans Docker

```powershell
Push-Location GestionStages-Backend
.\mvnw.cmd clean verify
Pop-Location

node --test GestionStages-CSR-Frontend/test/csr-api.test.mjs
```
