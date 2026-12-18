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
