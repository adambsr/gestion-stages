# Contrat métier V1

**Responsable — Ahmed Adam Boussarsar.** [Validation collective](../Repartition_et_Contrat_SpringBoot.md) avant codage. Ce document fixe les signatures, données, droits et invariants partagés avec [Afra en SSR](contrat-ssr.md) et [Khaled en REST/CSR](contrat-http.md). L'[architecture](architecture.md) décrit le stockage.

## Interface Java 17

Les deux contrôleurs injectent `StageMetierI` par constructeur. Une seule implémentation de production, `tn.iit.gestionstages.metier.impl.StageMetierImpl`, porte les transactions et les contrôles. Les identifiants fournis désignent les ressources ciblées. L'acteur courant vient exclusivement de la session authentifiée.

```java
package tn.iit.gestionstages.metier;

import java.util.List;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.EtatStage;

public interface StageMetierI {
    CompteVue consulterMonCompte();
    void definirActivationCompte(Long compteId, boolean actif);

    List<EtudiantVue> listerEtudiants();
    EtudiantVue consulterEtudiant(Long id);
    EtudiantVue ajouterEtudiant(EtudiantDonnees donnees, String motDePasseInitial);
    EtudiantVue modifierEtudiant(Long id, EtudiantDonnees donnees);
    void supprimerEtudiant(Long id);

    List<EnseignantVue> listerEnseignants();
    EnseignantVue consulterEnseignant(Long id);
    EnseignantVue ajouterEnseignant(EnseignantDonnees donnees, String motDePasseInitial);
    EnseignantVue modifierEnseignant(Long id, EnseignantDonnees donnees);
    void supprimerEnseignant(Long id);

    List<EntrepriseVue> listerEntreprises();
    EntrepriseVue consulterEntreprise(Long id);
    EntrepriseVue ajouterEntreprise(EntrepriseDonnees donnees);
    EntrepriseVue modifierEntreprise(Long id, EntrepriseDonnees donnees);
    void supprimerEntreprise(Long id);

    List<StageVue> listerStages();
    StageVue creerStage(StageDonnees donnees);
    StageVue modifierStage(Long stageId, StageDonnees donnees);
    void supprimerStage(Long stageId);
    StageVue affecterEncadrant(Long stageId, Long enseignantId);
    StageVue demarrerStage(Long stageId);
    StatistiquesStages consulterStatistiques();

    List<StageVue> listerStagesEncadres();
    List<StageVue> listerMesStages();
    StageVue consulterStage(Long stageId);
    EtatStage getEtat(Long stageId);
    List<HistoriqueVue> consulterHistorique(Long stageId);

    List<ReunionVue> listerReunions(Long stageId);
    ReunionVue ajouterReunion(Long stageId, ReunionDonnees donnees);
    ReunionVue modifierReunion(Long stageId, Long reunionId, ReunionDonnees donnees);
    void supprimerReunion(Long stageId, Long reunionId);

    List<ObservationVue> listerObservations(Long stageId);
    ObservationVue ajouterObservation(Long stageId, ObservationDonnees donnees);

    List<EtapeVue> listerEtapes(Long stageId);
    List<DeclarationVue> listerDeclarations(Long stageId, Long etapeId);
    DeclarationVue declarerAvancement(Long stageId, Long etapeId, AvancementDonnees donnees);
    EtapeVue validerEtape(Long stageId, Long etapeId, Long declarationId);

    List<LivrableVue> listerLivrables(Long stageId);
    LivrableVue deposerLivrable(Long stageId, LivrableDonnees donnees);
}
```

## Types publics

Dans les blocs de déclarations ci-dessous, chaque type public correspond à son propre fichier `NomDuType.java`. Répéter les lignes `package` et `import` du bloc concerné dans chaque fichier. Ces extraits documentent le futur socle.

### Énumérations

```java
package tn.iit.gestionstages.metier.enums;

public enum Role { ADMIN, ENSEIGNANT, ETUDIANT }
public enum EtatStage { PLANIFIE, EN_COURS, TERMINE }
public enum EtatEtape { A_FAIRE, SOUMISE, VALIDEE }
public enum TypeObservation { OBSERVATION, RECOMMANDATION }

public enum EvenementStage {
    CREATION_STAGE, MODIFICATION_STAGE, AFFECTATION, REAFFECTATION, DEMARRAGE,
    AJOUT_REUNION, MODIFICATION_REUNION, SUPPRESSION_REUNION, AJOUT_OBSERVATION,
    DECLARATION_AVANCEMENT, VALIDATION_ETAPE, DEPOT_LIVRABLE, CLOTURE_STAGE
}
```

### Entrées

```java
package tn.iit.gestionstages.metier.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.iit.gestionstages.metier.enums.TypeObservation;

public record EtudiantDonnees(String matricule, String nom, String prenom,
                              String email, String classe) {}
public record EnseignantDonnees(String nom, String prenom, String email,
                                String specialite) {}
public record EntrepriseDonnees(String raisonSociale, String adresse,
                                String email, String telephone) {}
public record StageDonnees(Long etudiantId, Long entrepriseId, String sujet,
                           LocalDate dateDebut, LocalDate dateFin) {}
public record ReunionDonnees(LocalDateTime dateHeure, String objet, String compteRendu) {}
public record ObservationDonnees(TypeObservation type, String contenu) {}
public record AvancementDonnees(String description) {}
public record LivrableDonnees(String titre, String description, String lien) {}
```

### Vues et indicateurs

```java
package tn.iit.gestionstages.metier.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.iit.gestionstages.metier.enums.*;

public record CompteVue(Long id, String email, Role role, boolean actif) {}

public record EtudiantVue(Long id, Long compteId, String matricule, String nom,
                         String prenom, String email, String classe, boolean actif) {}

public record EnseignantVue(Long id, Long compteId, String nom, String prenom,
                           String email, String specialite, boolean actif) {}

public record EntrepriseVue(Long id, String raisonSociale, String adresse,
                           String email, String telephone) {}

public record StageVue(Long id, Long etudiantId, String matriculeEtudiant,
                      String nomEtudiant, String prenomEtudiant, Long entrepriseId,
                      String raisonSociale, Long enseignantId, String nomEnseignant,
                      String prenomEnseignant, String sujet, LocalDate dateDebut,
                      LocalDate dateFin, EtatStage etat, int nombreEtapesValidees,
                      int nombreEtapes) {}

public record StatistiquesStages(long total, long planifies, long enCours,
                                 long termines, long affectes, long sansEncadrant) {}

public record ReunionVue(Long id, Long stageId, Long enseignantId, String auteur,
                        LocalDateTime dateHeure, String objet, String compteRendu) {}

public record ObservationVue(Long id, Long stageId, Long enseignantId, String auteur,
                            TypeObservation type, String contenu, Instant dateCreation) {}

public record EtapeVue(Long id, Long stageId, int ordre, String libelle, EtatEtape etat,
                      Long derniereDeclarationId, Long declarationValideeId,
                      Long validateurId, Instant dateValidation) {}

public record DeclarationVue(Long id, Long stageId, Long etapeId, Long etudiantId,
                            String description, Instant dateDeclaration) {}

public record LivrableVue(Long id, Long stageId, Long etudiantId, String titre,
                         String description, String lien, Instant dateDepot) {}

public record HistoriqueVue(Long id, Long stageId, EvenementStage evenement,
                           String auteur, Role roleAuteur, Instant dateEvenement,
                           String detail, EtatStage ancienEtat, EtatStage nouvelEtat) {}
```

## Validation et nullabilité

Tous les paramètres et champs sont obligatoires, sauf les exceptions ci-dessous. Les vues n'exposent ni entité, ni proxy, ni mot de passe. Une liste sans résultat vaut `[]`. Retirer les espaces extérieurs des textes, convertir une chaîne facultative vide en `null`. Conserver les mots de passe tels que saisis et ne jamais les journaliser.

| Champ | Contrainte |
|---|---|
| Identifiants | `Long` positif, généré côté serveur pour une création. Distinguer `compteId` de l'identifiant du profil. |
| Matricule | 1 à 30 caractères, unique. |
| Nom, prénom | 1 à 80 caractères chacun. |
| E-mail du compte | Adresse valide, 150 caractères maximum. Normaliser en minuscules avant comparaison et persistance, unicité tous rôles confondus. |
| Mot de passe initial | 8 caractères minimum, 72 octets UTF-8 maximum. Entrée de création uniquement. |
| Classe, spécialité | 1 à 50 et 1 à 100 caractères respectivement. |
| Entreprise | Raison sociale de 1 à 150 caractères. Adresse (250), e-mail valide (150) et téléphone (30) facultatifs, longueurs maximales entre parenthèses. |
| Stage | Sujet de 3 à 200 caractères, références existantes, `dateDebut <= dateFin`, bornes incluses. Les trois champs relatifs à l'encadrant sont nuls ensemble avant affectation. |
| Réunion | Heure locale `Africa/Tunis`, jour dans la période du stage. Objet de 1 à 150 caractères, compte rendu facultatif jusqu'à 4 000 caractères. |
| Observation, avancement | Type connu pour l'observation. Contenu ou description de 1 à 4 000 caractères. |
| Livrable | Titre de 1 à 150 caractères. Description jusqu'à 4 000 caractères et URL HTTP(S) absolue avec hôte jusqu'à 2 048 caractères. Les deux sont facultatifs individuellement, au moins un renseigné. Aucun téléchargement côté serveur. |
| Étape | Ordre de 1 à 3. `derniereDeclarationId` nul avant soumission. `declarationValideeId`, `validateurId` et `dateValidation` sont nuls ensemble jusqu'à validation. |
| Historique | Création avec `ancienEtat = null` et `nouvelEtat = PLANIFIE`. Les événements sans changement d'état du stage ont les deux états nuls. |
| Horodatages | Le serveur produit les `Instant` en UTC. Un auteur affiché est le prénom et le nom du profil ou « Administration ». |

Les champs de référence de `StageVue` reprennent les valeurs des profils et de l'entreprise. `validateurId` est un identifiant d'enseignant. Les listes de stages affichent les stages non terminés en premier, puis les plus récents par date de début et identifiant décroissants. Les réunions sont chronologiques, les étapes par ordre croissant, les déclarations par identifiant décroissant. Observations, livrables et historique sont du plus récent au plus ancien, avec l'identifiant décroissant pour départager deux dates égales.

## Autorisations par opération

`A` désigne ADMIN, `E` ENSEIGNANT, `S` ETUDIANT. Une étoile impose l'affectation actuelle de l'enseignant ou la propriété du stage par l'étudiant. Toute opération exige un compte actif. Les contrôles s'appliquent aussi aux appels directs du service.

| Opérations | Droit | Consommateur |
|---|---|---|
| `consulterMonCompte` | A, E, S | SSR et REST |
| `definirActivationCompte` | A | SSR |
| `listerEtudiants`, `consulterEtudiant`, `ajouterEtudiant`, `modifierEtudiant`, `supprimerEtudiant` | A | SSR |
| `listerEnseignants`, `consulterEnseignant`, `ajouterEnseignant`, `modifierEnseignant`, `supprimerEnseignant` | A | SSR |
| `listerEntreprises`, `consulterEntreprise`, `ajouterEntreprise`, `modifierEntreprise`, `supprimerEntreprise` | A | SSR |
| `listerStages`, `creerStage`, `modifierStage`, `supprimerStage` | A | SSR |
| `affecterEncadrant`, `demarrerStage`, `consulterStatistiques` | A | SSR |
| `listerStagesEncadres` | E, filtré par encadrant courant | REST |
| `listerMesStages` | S, filtré par propriétaire | REST |
| `consulterStage`, `getEtat`, `consulterHistorique` | A, E*, S* | SSR pour A, REST pour E et S |
| `listerReunions`, `listerObservations`, `listerEtapes`, `listerDeclarations`, `listerLivrables` | E*, S* | REST |
| `ajouterReunion`, `modifierReunion`, `supprimerReunion`, `ajouterObservation`, `validerEtape` | E* | REST |
| `declarerAvancement`, `deposerLivrable` | S* | REST |

L'enseignant retrouve ses étudiants via les stages affectés. L'administrateur consulte les indicateurs et l'historique synthétique. Les textes détaillés du suivi sont réservés aux participants. Vérifier le droit sur le stage puis l'appartenance de chaque enfant, y compris la chaîne stage → étape → déclaration. Un enfant d'un autre parent reste introuvable même si l'acteur peut consulter les deux parents.

## Comptes et référentiels

- Le chargement des identifiants relève de Spring Security via `CompteUserDetailsService.loadUserByUsername(String email)`. L'administrateur initial est créé une seule fois par configuration. Pas d'inscription publique.
- Créer dans une transaction le profil et le compte actif du rôle déduit de l'opération. Hacher le mot de passe avec BCrypt. Modifier l'e-mail sur le compte associé sans modifier le rôle ni le mot de passe.
- Réserver l'activation aux comptes étudiants et enseignants. Refuser la désactivation d'un profil engagé dans un stage non terminé. Un ancien encadrant réaffecté n'est plus engagé au titre de cette ancienne affectation.
- Supprimer profil et compte ensemble uniquement si aucune référence actuelle ou historique ne les utilise. Une entreprise liée à un stage reste protégée. Préférer la désactivation à la perte de l'historique.
- Au prochain appel, recharger le compte par son identifiant stable et relire l'affectation. Un compte supprimé ou désactivé perd l'accès, même si une ancienne session existe.

## Cycle de vie

```mermaid
stateDiagram-v2
    [*] --> PLANIFIE : Création par ADMIN
    PLANIFIE --> PLANIFIE : Affectation ou modification
    PLANIFIE --> EN_COURS : Démarrage par ADMIN
    EN_COURS --> EN_COURS : Suivi ou réaffectation
    EN_COURS --> TERMINE : Troisième étape validée
    TERMINE --> [*]
```

L'affectation et le démarrage sont deux décisions distinctes. Le dernier acte pédagogique de l'encadrant clôture le stage sans deuxième demande de validation.

### Stage

| Action | Conditions | Effets dans la transaction |
|---|---|---|
| Création par A | Étudiant actif, aucun autre stage `PLANIFIE` ou `EN_COURS` pour lui | `PLANIFIE` sans encadrant, trois étapes `A_FAIRE` et `CREATION_STAGE`. |
| Modification par A | `PLANIFIE` ou `EN_COURS`. Changement d'étudiant uniquement en planification, mêmes conditions que pour une création. | Modifier sujet, dates et entreprise. Refuser une période excluant une réunion conservée. Inscrire `MODIFICATION_STAGE`. |
| Suppression par A | `PLANIFIE` uniquement | Supprimer ensemble cette planification, ses trois étapes vierges et son historique associé. Préserver les référentiels. |
| Affectation par A | Stage non terminé, enseignant actif | Un seul encadrant. Première attribution `AFFECTATION`, remplacement `REAFFECTATION`. Conserver l'ancien et le nouveau dans la trace. Une affectation identique ne crée aucun doublon. |
| Démarrage par A | `PLANIFIE`, encadrant affecté, deux comptes actifs | `EN_COURS` et `DEMARRAGE`. Aucune tâche calendaire. |
| Troisième validation par E* | Trois étapes validées | `TERMINE` et `CLOTURE_STAGE` dans la transaction de validation. Lecture seule ensuite. |

Une réaffectation transfère l'accès à la requête suivante, y compris pour les réunions déjà créées. Les auteurs, les validations, leurs dates et les déclarations restent inchangés. Les dates sont prévisionnelles, une validation tardive reste possible. Aucune opération publique ne fixe directement un état ni ne valide le stage indépendamment de ses étapes.

### Progression et suivi

```mermaid
stateDiagram-v2
    [*] --> A_FAIRE
    A_FAIRE --> SOUMISE : Première déclaration
    SOUMISE --> SOUMISE : Révision conservée
    SOUMISE --> VALIDEE : Dernière version validée
    VALIDEE --> [*]
```

La boucle de révision conserve les déclarations successives. Une observation permet de demander des corrections sans perdre la version que l'encadrant a lue.

Créer dans l'ordre **Analyse et cadrage**, **Réalisation**, **Finalisation et rapport**. Toutes les écritures de suivi exigent `EN_COURS`.

| Acteur et opération | Transition et contrôle |
|---|---|
| S* déclare | Seule la première étape non validée accepte une déclaration. `A_FAIRE → SOUMISE`, ajout d'une ligne immuable. |
| S* révise | `SOUMISE → SOUMISE`, insertion d'une nouvelle déclaration avec un autre identifiant. Conserver toutes les versions. |
| E* valide | `SOUMISE → VALIDEE` pour la dernière déclaration de la bonne étape. Vérifier les étapes précédentes. Conserver déclaration validée, enseignant et date. |
| E* demande une correction | Ajouter une observation ou recommandation. L'étape reste soumise et révisable. |
| E* gère les réunions | Création, modification complète ou suppression sur son stage. Une modification conserve le créateur. |
| S* dépose un livrable | Ajout au stage indépendamment des étapes. Aucun fichier binaire. |

Une étape validée est définitive. Une version dépassée ou une validation répétée produit un conflit sans écriture. Illustration de la règle de concurrence — l'encadrant ouvre la version 71, l'étudiant dépose 72, l'appel `validerEtape(12L, 32L, 71L)` échoue. Après relecture, seule la version 72 est acceptable.

### Historique et statistiques

Tracer chaque action réussie via `EvenementStage`. Une révision produit aussi `DECLARATION_AVANCEMENT`. Pour la dernière étape, inscrire `VALIDATION_ETAPE` puis `CLOTURE_STAGE`. Associer le stage, l'auteur authentifié, son rôle, l'heure et un résumé factuel avec les identifiants utiles. Omettre le contenu des déclarations, comptes rendus, observations, URL et secrets. Aucune édition séparée de l'historique.

`nombreEtapes` vaut 3, `nombreEtapesValidees` compte uniquement les étapes `VALIDEE`. Les statistiques portent sur tous les stages conservés, y compris les terminés. Compter les stages ayant actuellement un encadrant, sans cumuler les réaffectations. Vérifier `total = planifies + enCours + termines = affectes + sansEncadrant`, y compris lorsque la base est vide.

## Échecs et atomicité

Exceptions non vérifiées du package `tn.iit.gestionstages.metier.exception`, toutes dérivées de `RuntimeException` avec un message métier. Les adaptateurs web déterminent le statut HTTP.

| Exception | Cause |
|---|---|
| `ValidationMetierException` | Donnée invalide. `getChamps()` retourne un `Map<String,String>` de messages par champ, éventuellement vide. |
| `RessourceIntrouvableException` | Cible absente ou enfant étranger au parent. |
| `AccesInterditException` | Rôle ou accès au stage insuffisant. |
| `ConflitMetierException` | Doublon, référence encore utilisée, transition illégale, version dépassée ou conflit concurrent. |

Vérifier les rôles puis les ressources dans la transaction. Verrouiller l'étudiant pour garantir un seul stage ouvert, le stage pour toute mutation du suivi, transition ou réaffectation. Vérifier de nouveau la dernière version sous verrou. Les échecs annulent toutes les écritures de l'opération, historique compris. La sécurité traite l'absence de session en amont.
