# GestionStages — Backend Spring Boot

Cette application Spring Boot fournit deux interfaces dans un seul JAR et un seul conteneur. Les contrôleurs `web.ssr` rendent les pages Thymeleaf et utilisent une session Spring Security. Les contrôleurs `web.rest` servent l’API JSON sous `/api/` avec JWT et CSRF pour le client CSR.

Le [guide de lancement](../README.md) décrit le service Compose `backend`, MariaDB et le frontend statique CSR.

## Maven sans Docker

Depuis ce dossier, avec un JDK 17 ou 21.

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Les tests utilisent H2 en mémoire. Pour le profil `local`, configurer MariaDB et fournir `GESTION_STAGES_CSR_CLE`. Renseigner `ADMIN_EMAIL` et `ADMIN_PASSWORD` lors de la première initialisation. En HTTP local, définir `SERVER_ADDRESS=127.0.0.1` et `GESTION_STAGES_CSR_HTTP_LOCAL=true`. Voir le [guide MariaDB](docs/guides/installation-locale.md).

## Références

- [Contrat SSR](docs/contrat-ssr.md), [contrat HTTP](docs/contrat-http.md) et [contrat métier](docs/contrat-metier.md)
- [Rapport de cours](docs/rapport/rapport.md) et [sources UML](docs/uml/README.md)
