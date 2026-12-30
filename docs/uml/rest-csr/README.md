# Partie 2 — CSR

**Khaled Cherif**

## Diagramme de déploiement

[Source Mermaid](deploiement.mmd)

Le navigateur charge l’interface CSR et appelle l’API sur le même port publié sur la boucle locale du poste de démonstration. Les pages statiques et les contrôleurs sont livrés dans le même JAR Spring Boot. Ce déploiement sert aussi le SSR et partage la même base. MariaDB est joignable sur le réseau Compose, et son volume conserve les données et les révocations JWT lorsque le conteneur applicatif redémarre.

## Découpage physique

[Source Mermaid](decoupage-physique.mmd)

Le navigateur exécute les modules JavaScript, appelle l’API JSON avec `fetch` et actualise le DOM. Le serveur contrôle l’accès aux pages CSR protégées et aux endpoints, vérifie le JWT reçu en cookie `HttpOnly` et exige un en-tête CSRF pour les écritures. Les contrôleurs REST adaptent les DTO aux appels de `StageMetierI`, ce qui permet au CSR et au SSR de réutiliser les mêmes règles métier et la même persistance.
