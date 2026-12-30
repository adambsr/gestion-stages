# UML de la livraison S1 2026–2027

Les 12 sources Mermaid décrivent l'application effectivement intégrée. Elles ont été analysées avec Mermaid et rendues en [SVG pour le rapport](../rapport/figures/). Chaque figure du rapport porte sa légende et une justification du choix représenté.

| Vue | Source | Lecture et justification |
|---|---|---|
| Paquetages | [paquetages](metier-persistance/paquetages.mmd) | Les adaptateurs SSR et REST convergent vers `StageMetierI`; le métier seul utilise les repositories. Ce découpage évite de dupliquer les règles. |
| Classes métier | [classes-metier](metier-persistance/classes-metier.mmd) | Opérations représentatives du service transactionnel, de l'identité courante et des dépendances JPA. |
| Classes persistance | [classes-persistance](metier-persistance/classes-persistance.mmd) | Entités, cardinalités, historique et révocations CSR persistantes. |
| Classes SSR | [classes-presentation SSR](ssr/classes-presentation.mmd) | Contrôleurs, formulaires et contrat métier utilisés par Thymeleaf. |
| Classes REST | [classes-presentation CSR](rest-csr/classes-presentation.mmd) | Chaîne JWT/CSRF, contrôleurs, mapper et contrat métier commun. |
| Découpage physique SSR | [découpage SSR](ssr/decoupage-physique.mmd) | Le serveur rend les pages avec Thymeleaf et conserve la session. |
| Découpage physique CSR | [découpage CSR](rest-csr/decoupage-physique.mmd) | Le navigateur appelle l'API JSON et met le DOM à jour. |
| Déploiement global | [déploiement](metier-persistance/deploiement.mmd) | Navigateur, application et base MariaDB en trois tiers, avec volume nommé. |
| Déploiement CSR | [déploiement CSR](rest-csr/deploiement.mmd) | Détaille le JWT, les pages statiques et le réseau Compose. |
| États et transitions | [états du stage](metier-persistance/etats-stage.mmd) | Démarrage administrateur et clôture uniquement après la troisième validation. |
| Séquence SSR | [création et affectation](ssr/sequence-creation-affectation.mmd) | Formulaire, CSRF, adaptation MVC et redirection après succès. |
| Séquence CSR | [déclaration et validation](rest-csr/sequence-declaration-validation.mmd) | JWT, CSRF, versions, conflit 409 et actualisation du client. |

Après modification d'une source, la rendre à nouveau et remplacer son SVG. Contrôler les libellés, routes, classes et associations à la taille de remise.
