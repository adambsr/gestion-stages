# Vérification de l'interface SSR (Jalon 6)

Branche `feature/ssr`, commit 0caab3f, issue de `main` e4d247b. Vérification le 23 décembre 2026 avec Spring Boot 3.3.13 et une release Java 17.

## Suite automatique sur H2

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd test "-Dtest=*SsrTest"
```

La suite complète recense 449 cas : 376 réussis, 73 ignorés (suites MariaDB facultatives), aucun échec. La suite SSR représente 111 cas, tous réussis. Fusionnée localement avec la branche `fix/matricule-duplique`, la suite complète recense 459 cas, 382 réussis, 77 ignorés, aucun échec.

| Classe | Cas | Contenu |
|---|---:|---|
| `NavigationSsrTest` | 11 | Connexion, déconnexion, layout, rôles, pages d'erreur |
| `EtudiantSsrTest` | 20 | CRUD, mots de passe, doublons, champs non autorisés |
| `EnseignantSsrTest` | 19 | CRUD, mots de passe, suppression refusée |
| `EntrepriseSsrTest` | 14 | CRUD, champs facultatifs, échappement HTML |
| `CompteSsrTest` | 10 | Activation, origine inconnue, perte d'accès |
| `StageSsrTest` | 20 | Création, détail, modification, suppression, lecture seule |
| `SuiviStageSsrTest` | 17 | Affectation, démarrage, état, historique, statistiques |

Les tests passent par le vrai formulaire de connexion et utilisent les services réels de `StageMetierI`. Chaque contrôleur est aussi testé sans jeton CSRF (403, sans écriture) et avec des identifiants invalides (400 ou 404). `@WithMockUser` n'est pas utilisable ici, car le filtre de compte actif attend un `ComptePrincipal`.

## Recette dans Chrome sur MariaDB 10.11

Parcours réalisé avec les données fictives :

1. Connexion refusée puis acceptée, redirection selon le rôle.
2. Ajout d'une étudiante, d'une enseignante et d'une entreprise, avec refus des mots de passe différents.
3. Création d'un stage, refus des dates inversées et d'un second stage ouvert.
4. Refus du démarrage sans encadrant, affectation, démarrage, changement d'encadrant.
5. Historique et six statistiques comparés à la liste des stages.
6. Refus de supprimer ou de désactiver un profil engagé, et de supprimer une entreprise liée à un stage.
7. Accès refusé (403) aux comptes étudiant et enseignant, envoi sans jeton CSRF refusé.
8. Déconnexion, puis retour arrière sans accès à la page.

Affichage vérifié à 390, 800 et 1000 pixels de large, sans débordement.

## Limites

- Les pages `/csr/enseignant.html` et `/csr/etudiant.html` dépendent de `feature/rest-csr`. La recette commune à trois acteurs reste à faire après fusion.
- Aucune vérification Docker n'a été faite ici, elle revient à Adam.
