# Guide de développement — Afra Kout (SSR)

Après validation et fusion du Jalon 5, utiliser le backend commun et sa [procédure d'installation locale](installation-locale.md). Les 41 opérations de `StageMetierI` sont disponibles. Le login, la navigation d'authentification et la protection des routes sont déjà livrés. Les contrôleurs et pages métier d'administration sont à réaliser.

## Branche et fichiers

```powershell
git switch main
git pull --ff-only origin main
git switch -c feature/ssr
.\mvnw.cmd clean verify
```

Si la branche existe déjà, la sélectionner et intégrer le main validé avec coordination d'Adam, en préservant les modifications en cours. Travailler dans `web.ssr`, `web.ssr.form`, `web.ssr.exception`, les templates, fragments, messages et assets SSR. Coordonner les styles communs avec Khaled. Pour la sécurité, conserver le contrat des routes existantes et contacter Adam si une adaptation est nécessaire.

Lire le [contrat SSR](../contrat-ssr.md) et le [contrat métier](../contrat-metier.md). Le [guide Security](../security.md) décrit précisément la connexion et CSRF.

## Ordre proposé

1. Reprendre les vues login et 403 minimales, réaliser le layout, la navigation, le pied de page et les pages d'erreur conformes.
2. Réaliser le CRUD des étudiants et enseignants, puis des entreprises. Lister, consulter, créer, modifier, supprimer. Gérer l'activation à part, à partir de compteId.
3. Réaliser la liste et le détail des stages, les formulaires, l'affectation/réaffectation et le démarrage.
4. Afficher les états, l'historique et les six statistiques.
5. Exécuter les tests MVC et la recette réelle dans le navigateur.

## Services à injecter

Une dépendance de constructeur sur `StageMetierI`, comme prévu par le professeur. Les contrôleurs adaptent les formulaires et les vues ; les services appliquent l'ensemble des règles métier.

| Parcours | Opérations et types |
|---|---|
| Navigation | consulterMonCompte → CompteVue |
| Étudiants | listerEtudiants, consulterEtudiant, ajouterEtudiant, modifierEtudiant, supprimerEtudiant ; EtudiantDonnees/EtudiantVue |
| Enseignants | listerEnseignants, consulterEnseignant, ajouterEnseignant, modifierEnseignant, supprimerEnseignant ; EnseignantDonnees/EnseignantVue |
| Entreprises | listerEntreprises, consulterEntreprise, ajouterEntreprise, modifierEntreprise, supprimerEntreprise ; EntrepriseDonnees/EntrepriseVue |
| Activation | definirActivationCompte(compteId, actif) |
| Stages | listerStages, consulterStage, creerStage, modifierStage, supprimerStage ; StageDonnees/StageVue |
| Affectation et démarrage | affecterEncadrant(stageId, enseignantId), demarrerStage(stageId) |
| Indicateurs | getEtat, consulterHistorique, consulterStatistiques |

Les tableaux de routes, noms de formulaires et attributs du modèle sont fixés dans le contrat SSR. Distinguer identifiant du compte, identifiant de profil, identifiant d'entreprise et identifiant du stage. Préserver les références et états retournés par le métier.

## Conventions des TP

Suivre les TP Thymeleaf 6 et 7 : constructeur, layout dialect, `th:object`, `th:field`, `th:errors`, `@Valid` avec `BindingResult` immédiatement après le formulaire, puis redirection après mutation réussie. Limiter les champs liés via InitBinder.

Les créations de compte comprennent le mot de passe initial et sa confirmation dans le formulaire. Seul le mot de passe initial est transmis au service. Une erreur ne doit jamais le réafficher. Les modifications conservent le hash existant.

Pour POST, utiliser `th:action` avec les URL générées par Thymeleaf et le champ CSRF automatiquement fourni. Les liens GET servent à la consultation. Le formulaire POST /logout conserve le jeton et suit la redirection.

Mapper ValidationMetierException vers BindingResult par champ, ConflitMetierException vers le formulaire ou un flash erreur, AccesInterditException vers 403 et RessourceIntrouvableException vers 404. Les formulaires invalides conservent les champs autorisés et les listes de sélection, conformément au contrat. La sécurité traite les sessions et les refus avant MVC.

## Tests et recette

```powershell
.\mvnw.cmd test "-Dtest=*SsrTest"
.\mvnw.cmd clean verify
```

Les tests isolés peuvent utiliser des doubles de StageMetierI. Pour les tests d'intégration réels, privilégier les comptes H2 fictifs et les principals réellement produits par la connexion, ou les fixtures du support de test. Un utilisateur Spring générique ne contient pas le compteId attendu par le métier.

Recette locale avec MariaDB et la procédure de connexion : créer les référentiels, créer une planification, refuser le doublon de stage ouvert, affecter un enseignant actif et démarrer. Vérifier validation/formulaires, accès interdit, CSRF, suppression impossible d'un profil référencé, statistiques et historique. La base demo permet de consulter les différents états dès le début.

## Livraison

Ouvrir une PR de feature/ssr vers main avec fichiers concernés, cas testés et résultats constatés. Relire les changements de sécurité avec Adam et les assets partagés avec Khaled. Afra assure les diagrammes SSR, la séquence création/affectation, les captures et la partie SSR du rapport et de la vidéo. Toutes les opérations Docker restent à Adam.
