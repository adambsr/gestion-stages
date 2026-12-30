# Livraison académique et PR finale

## Dossier de remise

- Sources de `GestionStages/` sur la branche finale, sans `.env*`, journaux, JWT, captures contenant des secrets ou base de données.
- Rapport S1 2026–2027 : partir de [rapport.md](rapport.md), insérer les douze figures de [l'index UML](../uml/README.md), leurs légendes et justifications, puis exporter et relire le PDF de 15 à 20 pages hors annexes. Le titre S1 suit la confirmation d'Adam ; le pied de page S2 contradictoire de l'énoncé n'est pas recopié.
- Vidéo à trois, cible indicative de 8 à 10 minutes : Adam présente l'architecture et le déploiement ; Afra crée et affecte un stage en SSR ; Khaled montre connexion et suivi CSR enseignant/étudiant ainsi que l'administration CSR ; Afra compare les statistiques ; Adam montre les résultats de tests et la conservation des données ; conclusion commune.
- Preuves identifiables par membre : commits et PR, figures, résultats de tests et captures sans données sensibles. N'affirmer que les contrôles effectivement exécutés.

## Texte préparatoire de la PR

**Titre :** `Jalon 7 — intégrer SSR/CSR, vérifier les parcours et préparer la livraison`

**Résumé :** parité de l'administration entre Thymeleaf et CSR, chaînes d'authentification distinctes, JWT/CSRF CSR et révocation persistante, recette à trois rôles, UML et documentation de livraison.

**Vérifications :** joindre les résultats définitifs de `clean verify`, `node --test`, MariaDB native dédiée, recette HTTP/bureau/mobile et persistance après restart et recréation. Indiquer le nom du projet Compose de test sans publier son environnement interpolé.

**Points de revue :** vérifier les modifications de Khaled dans le socle d'Adam, le comportement SSR d'Afra, la correspondance des contrats et diagrammes, la séparation des cookies, les droits métier et l'absence de secrets. Recueillir l'accord explicite d'Afra, Khaled et Adam sur la même révision des contrats JWT/parité avant fusion. Aucune approbation n'est présumée.

**Fusion :** protéger `main`, ne pas pousser directement dessus. Exécuter la vérification Maven après la dernière correction et demander la revue d'au moins un autre membre. Ne marquer la livraison prête qu'une fois les portes ouvertes de la [recette](recette-jalon7.md) fermées.
