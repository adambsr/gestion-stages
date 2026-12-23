package tn.iit.gestionstages.metier.impl;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Supplier;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import jakarta.validation.Validator;
import org.hibernate.Hibernate;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.*;
import tn.iit.gestionstages.metier.exception.*;
import tn.iit.gestionstages.model.*;
import tn.iit.gestionstages.repository.*;
import tn.iit.gestionstages.security.ActeurCourant;

@Service
@Transactional(readOnly = true)
public class StageMetierImpl implements StageMetierI {

    private final CompteRepository comptes;
    private final EtudiantRepository etudiants;
    private final EnseignantRepository enseignants;
    private final EntrepriseRepository entreprises;
    private final StageRepository stages;
    private final EtapeProgressionRepository etapes;
    private final DeclarationAvancementRepository declarations;
    private final ReunionSuiviRepository reunions;
    private final ObservationRepository observations;
    private final LivrableRepository livrables;
    private final HistoriqueStageRepository historiques;
    private final MetierMapper mapper;
    private final ActeurCourant acteurCourant;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;
    private final EntityManager entityManager;

    public StageMetierImpl(CompteRepository comptes, EtudiantRepository etudiants,
            EnseignantRepository enseignants, EntrepriseRepository entreprises, StageRepository stages,
            EtapeProgressionRepository etapes, DeclarationAvancementRepository declarations,
            ReunionSuiviRepository reunions, ObservationRepository observations, LivrableRepository livrables,
            HistoriqueStageRepository historiques, MetierMapper mapper, ActeurCourant acteurCourant,
            PasswordEncoder passwordEncoder, Validator validator, EntityManager entityManager) {
        this.comptes = comptes;
        this.etudiants = etudiants;
        this.enseignants = enseignants;
        this.entreprises = entreprises;
        this.stages = stages;
        this.etapes = etapes;
        this.declarations = declarations;
        this.reunions = reunions;
        this.observations = observations;
        this.livrables = livrables;
        this.historiques = historiques;
        this.mapper = mapper;
        this.acteurCourant = acteurCourant;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
        this.entityManager = entityManager;
    }

    @Override
    public CompteVue consulterMonCompte() {
        return mapper.versVue(acteurCourant.compte());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void definirActivationCompte(Long compteId, boolean actif) {
        role(Role.ADMIN);
        ecrire(() -> {
            Compte compte = verrouillerCompte(compteId);
            conflit(compte.getRole() != Role.ADMIN, "L'activation est réservée aux profils étudiants et enseignants.");
            if (!actif) {
                if (compte.getRole() == Role.ETUDIANT) {
                    Etudiant etudiant = etudiants.findByCompteId(compte.getId()).orElseThrow(this::profilIncoherent);
                    verrouillerEtudiant(etudiant.getId());
                    conflit(!stages.existsByEtudiantIdAndEtatNot(etudiant.getId(), EtatStage.TERMINE),
                            "Un stage non terminé utilise cet étudiant.");
                } else {
                    Enseignant enseignant = enseignants.findByCompteId(compte.getId()).orElseThrow(this::profilIncoherent);
                    conflit(!stages.existsByEnseignantIdAndEtatNot(enseignant.getId(), EtatStage.TERMINE),
                            "Un stage non terminé utilise cet enseignant.");
                }
            }
            compte.setActif(actif);
            return null;
        });
    }

    @Override
    public List<EtudiantVue> listerEtudiants() {
        role(Role.ADMIN);
        return etudiants.findAllByOrderByNomAscPrenomAscIdAsc().stream().map(mapper::versVue).toList();
    }

    @Override
    public EtudiantVue consulterEtudiant(Long id) {
        role(Role.ADMIN);
        return mapper.versVue(etudiant(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EtudiantVue ajouterEtudiant(EtudiantDonnees donnees, String motDePasseInitial) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Compte compte = nouveauCompte(donnees.email(), motDePasseInitial, Role.ETUDIANT);
            Etudiant etudiant = new Etudiant();
            etudiant.setCompte(compte);
            remplir(etudiant, donnees);
            valider(etudiant);
            conflit(matriculeDisponible(etudiant.getMatricule(), null), "Ce matricule est déjà utilisé.");
            comptes.save(compte);
            return mapper.versVue(etudiants.save(etudiant));
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EtudiantVue modifierEtudiant(Long id, EtudiantDonnees donnees) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Etudiant etudiant = verrouillerEtudiant(id);
            // Lecture avant remplir : une requete JPA ecrirait sinon le doublon en base avant le controle.
            boolean matriculeDisponible = matriculeDisponible(texte(donnees.matricule()), id);
            remplir(etudiant, donnees);
            valider(etudiant);
            conflit(matriculeDisponible, "Ce matricule est déjà utilisé.");
            modifierEmail(etudiant.getCompte(), donnees.email());
            return mapper.versVue(etudiant);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void supprimerEtudiant(Long id) {
        role(Role.ADMIN);
        ecrire(() -> {
            Etudiant etudiant = verrouillerEtudiant(id);
            Compte compte = etudiant.getCompte();
            conflit(!stages.existsByEtudiantId(id) && !declarations.existsByEtudiantId(id)
                    && !livrables.existsByEtudiantId(id) && !historiques.existsByAuteurId(compte.getId()),
                    "Cet étudiant est encore référencé.");
            etudiants.delete(etudiant);
            etudiants.flush();
            comptes.delete(compte);
            return null;
        });
    }

    @Override
    public List<EnseignantVue> listerEnseignants() {
        role(Role.ADMIN);
        return enseignants.findAllByOrderByNomAscPrenomAscIdAsc().stream().map(mapper::versVue).toList();
    }

    @Override
    public EnseignantVue consulterEnseignant(Long id) {
        role(Role.ADMIN);
        return mapper.versVue(enseignant(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnseignantVue ajouterEnseignant(EnseignantDonnees donnees, String motDePasseInitial) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Compte compte = nouveauCompte(donnees.email(), motDePasseInitial, Role.ENSEIGNANT);
            Enseignant enseignant = new Enseignant();
            enseignant.setCompte(compte);
            remplir(enseignant, donnees);
            valider(enseignant);
            comptes.save(compte);
            return mapper.versVue(enseignants.save(enseignant));
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnseignantVue modifierEnseignant(Long id, EnseignantDonnees donnees) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Enseignant enseignant = enseignant(id);
            verrouillerCompte(enseignant.getCompte().getId());
            entityManager.refresh(enseignant);
            remplir(enseignant, donnees);
            valider(enseignant);
            modifierEmail(enseignant.getCompte(), donnees.email());
            return mapper.versVue(enseignant);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void supprimerEnseignant(Long id) {
        role(Role.ADMIN);
        ecrire(() -> {
            Enseignant enseignant = enseignant(id);
            Compte compte = verrouillerCompte(enseignant.getCompte().getId());
            conflit(!stages.existsByEnseignantId(id) && !reunions.existsByEnseignantId(id)
                    && !observations.existsByEnseignantId(id) && !etapes.existsByValidateurId(id)
                    && !historiques.existsByEncadrantAffecteId(id)
                    && !historiques.existsByAuteurId(compte.getId()), "Cet enseignant est encore référencé.");
            enseignants.delete(enseignant);
            enseignants.flush();
            comptes.delete(compte);
            return null;
        });
    }

    @Override
    public List<EntrepriseVue> listerEntreprises() {
        role(Role.ADMIN);
        return entreprises.findAllByOrderByRaisonSocialeAscIdAsc().stream().map(mapper::versVue).toList();
    }

    @Override
    public EntrepriseVue consulterEntreprise(Long id) {
        role(Role.ADMIN);
        return mapper.versVue(entreprise(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EntrepriseVue ajouterEntreprise(EntrepriseDonnees donnees) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Entreprise entreprise = new Entreprise();
            remplir(entreprise, donnees);
            valider(entreprise);
            return mapper.versVue(entreprises.save(entreprise));
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EntrepriseVue modifierEntreprise(Long id, EntrepriseDonnees donnees) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Entreprise entreprise = entreprise(id);
            remplir(entreprise, donnees);
            valider(entreprise);
            return mapper.versVue(entreprise);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void supprimerEntreprise(Long id) {
        role(Role.ADMIN);
        ecrire(() -> {
            Entreprise entreprise = entreprise(id);
            conflit(!stages.existsByEntrepriseId(id), "Cette entreprise accueille encore des stages.");
            entreprises.delete(entreprise);
            return null;
        });
    }

    @Override
    public List<StageVue> listerStages() {
        role(Role.ADMIN);
        return stages.findAll().stream().map(this::vue).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StageVue creerStage(StageDonnees donnees) {
        role(Role.ADMIN);
        donnees(donnees);
        return ecrire(() -> {
            Etudiant etudiant = verrouillerEtudiant(donnees.etudiantId());
            compteProfil(etudiant.getCompte(), Role.ETUDIANT);
            disponible(etudiant.getId());
            Stage stage = new Stage();
            stage.setEtudiant(etudiant);
            stage.setEntreprise(entreprise(donnees.entrepriseId()));
            stage.setSujet(texte(donnees.sujet()));
            stage.setDateDebut(donnees.dateDebut());
            stage.setDateFin(donnees.dateFin());
            stage.setEtat(EtatStage.PLANIFIE);
            valider(stage);
            dates(stage.getDateDebut(), stage.getDateFin());
            stages.save(stage);
            List<String> libelles = List.of("Analyse et cadrage", "Réalisation", "Finalisation et rapport");
            for (int i = 0; i < libelles.size(); i++) {
                EtapeProgression etape = new EtapeProgression();
                etape.setOrdre(i + 1);
                etape.setLibelle(libelles.get(i));
                etape.setEtat(EtatEtape.A_FAIRE);
                stage.ajouterEtape(etape);
                etapes.save(etape);
            }
            evenement(stage, EvenementStage.CREATION_STAGE, "Création du stage", null, EtatStage.PLANIFIE, null);
            return vue(stage);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StageVue modifierStage(Long stageId, StageDonnees donnees) {
        role(Role.ADMIN);
        donnees(donnees);
        id(donnees.etudiantId());
        return ecrire(() -> {
            Stage stage = verrouillerStage(stageId, donnees.etudiantId(), null);
            nonTermine(stage);
            if (!stage.getEtudiant().getId().equals(donnees.etudiantId())) {
                conflit(stage.getEtat() == EtatStage.PLANIFIE, "L'étudiant ne peut plus être remplacé.");
                Etudiant nouveau = etudiant(donnees.etudiantId());
                compteProfil(nouveau.getCompte(), Role.ETUDIANT);
                disponible(nouveau.getId());
                stage.setEtudiant(nouveau);
            }
            stage.setEntreprise(entreprise(donnees.entrepriseId()));
            stage.setSujet(texte(donnees.sujet()));
            stage.setDateDebut(donnees.dateDebut());
            stage.setDateFin(donnees.dateFin());
            valider(stage);
            dates(stage.getDateDebut(), stage.getDateFin());
            for (ReunionSuivi reunion : reunions.findByStageIdOrderByDateHeureAscIdAsc(stageId)) {
                dateReunion(stage, reunion.getDateHeure().toLocalDate());
            }
            evenement(stage, EvenementStage.MODIFICATION_STAGE, "Modification des informations du stage", null, null, null);
            return vue(stage);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void supprimerStage(Long stageId) {
        role(Role.ADMIN);
        ecrire(() -> {
            Stage stage = verrouillerStage(stageId, null, null);
            conflit(stage.getEtat() == EtatStage.PLANIFIE, "Seule une planification peut être supprimée.");
            List<EtapeProgression> liste = etapesFraiches(stageId);
            conflit(liste.stream().allMatch(e -> e.getEtat() == EtatEtape.A_FAIRE
                    && e.getDeclarationValidee() == null && e.getValidateur() == null && e.getDateValidation() == null
                    && declarations.findFirstByEtapeIdOrderByIdDesc(e.getId()).isEmpty())
                    && reunions.findByStageIdOrderByDateHeureAscIdAsc(stageId).isEmpty()
                    && observations.findByStageIdOrderByDateCreationDescIdDesc(stageId).isEmpty()
                    && livrables.findByStageIdOrderByDateDepotDescIdDesc(stageId).isEmpty(),
                    "Cette planification contient déjà un suivi.");
            historiques.deleteAll(historiques.findByStageIdOrderByDateEvenementDescIdDesc(stageId));
            etapes.deleteAll(liste);
            etapes.flush();
            stages.delete(stage);
            return null;
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StageVue affecterEncadrant(Long stageId, Long enseignantId) {
        role(Role.ADMIN);
        id(enseignantId);
        return ecrire(() -> {
            Stage stage = verrouillerStage(stageId, null, enseignantId);
            nonTermine(stage);
            Enseignant nouveau = enseignant(enseignantId);
            compteProfil(nouveau.getCompte(), Role.ENSEIGNANT);
            Enseignant ancien = stage.getEnseignant();
            if (ancien != null && ancien.getId().equals(enseignantId)) {
                return vue(stage);
            }
            stage.setEnseignant(nouveau);
            evenement(stage, ancien == null ? EvenementStage.AFFECTATION : EvenementStage.REAFFECTATION,
                    "Encadrant " + (ancien == null ? "absent" : ancien.getId()) + " remplacé par " + enseignantId,
                    null, null, nouveau);
            return vue(stage);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StageVue demarrerStage(Long stageId) {
        role(Role.ADMIN);
        return ecrire(() -> {
            Stage stage = verrouillerStage(stageId, null, null);
            conflit(stage.getEtat() == EtatStage.PLANIFIE, "Le stage n'est pas en planification.");
            conflit(stage.getEnseignant() != null, "Un encadrant doit être affecté.");
            compteProfil(stage.getEtudiant().getCompte(), Role.ETUDIANT);
            compteProfil(stage.getEnseignant().getCompte(), Role.ENSEIGNANT);
            List<EtapeProgression> liste = etapesFraiches(stageId);
            troisEtapes(liste);
            conflit(liste.stream().allMatch(e -> e.getEtat() == EtatEtape.A_FAIRE),
                    "Les étapes initiales sont incohérentes.");
            stage.setEtat(EtatStage.EN_COURS);
            evenement(stage, EvenementStage.DEMARRAGE, "Démarrage du stage",
                    EtatStage.PLANIFIE, EtatStage.EN_COURS, null);
            return vue(stage);
        });
    }

    @Override
    public StatistiquesStages consulterStatistiques() {
        role(Role.ADMIN);
        List<Stage> liste = stages.findAll();
        long planifies = liste.stream().filter(s -> s.getEtat() == EtatStage.PLANIFIE).count();
        long enCours = liste.stream().filter(s -> s.getEtat() == EtatStage.EN_COURS).count();
        long termines = liste.stream().filter(s -> s.getEtat() == EtatStage.TERMINE).count();
        long affectes = liste.stream().filter(s -> s.getEnseignant() != null).count();
        return new StatistiquesStages(liste.size(), planifies, enCours, termines, affectes, liste.size() - affectes);
    }

    @Override
    public List<StageVue> listerStagesEncadres() {
        Compte compte = role(Role.ENSEIGNANT);
        Long id = enseignants.findByCompteId(compte.getId())
                .orElseThrow(() -> new AccesInterditException("Profil enseignant absent.")).getId();
        return stages.findByEnseignantId(id).stream().map(this::vue).toList();
    }

    @Override
    public List<StageVue> listerMesStages() {
        Compte compte = role(Role.ETUDIANT);
        Long id = etudiants.findByCompteId(compte.getId())
                .orElseThrow(() -> new AccesInterditException("Profil étudiant absent.")).getId();
        return stages.findByEtudiantId(id).stream().map(this::vue).toList();
    }

    @Override
    public StageVue consulterStage(Long stageId) {
        return vue(stageAccessible(stageId, true));
    }

    @Override
    public EtatStage getEtat(Long stageId) {
        return stageAccessible(stageId, true).getEtat();
    }

    @Override
    public List<HistoriqueVue> consulterHistorique(Long stageId) {
        stageAccessible(stageId, true);
        return historiques.findByStageIdOrderByDateEvenementDescIdDesc(stageId).stream()
                .map(h -> mapper.versVue(h, auteur(h.getAuteur()))).toList();
    }

    @Override
    public List<ReunionVue> listerReunions(Long stageId) {
        stageAccessible(stageId, false);
        return reunions.findByStageIdOrderByDateHeureAscIdAsc(stageId).stream().map(mapper::versVue).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReunionVue ajouterReunion(Long stageId, ReunionDonnees donnees) {
        role(Role.ENSEIGNANT);
        donnees(donnees);
        return ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ENSEIGNANT);
            ReunionSuivi reunion = new ReunionSuivi();
            reunion.setStage(stage);
            reunion.setEnseignant(stage.getEnseignant());
            remplir(reunion, donnees);
            valider(reunion);
            dateReunion(stage, reunion.getDateHeure().toLocalDate());
            reunions.save(reunion);
            evenement(stage, EvenementStage.AJOUT_REUNION, "Ajout de la réunion " + reunion.getId(), null, null, null);
            return mapper.versVue(reunion);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReunionVue modifierReunion(Long stageId, Long reunionId, ReunionDonnees donnees) {
        role(Role.ENSEIGNANT);
        donnees(donnees);
        id(reunionId);
        return ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ENSEIGNANT);
            ReunionSuivi reunion = reunions.findByIdAndStageId(reunionId, stageId).orElseThrow(this::introuvable);
            entityManager.refresh(reunion);
            remplir(reunion, donnees);
            valider(reunion);
            dateReunion(stage, reunion.getDateHeure().toLocalDate());
            evenement(stage, EvenementStage.MODIFICATION_REUNION, "Modification de la réunion " + reunionId, null, null, null);
            return mapper.versVue(reunion);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void supprimerReunion(Long stageId, Long reunionId) {
        role(Role.ENSEIGNANT);
        id(reunionId);
        ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ENSEIGNANT);
            ReunionSuivi reunion = reunions.findByIdAndStageId(reunionId, stageId).orElseThrow(this::introuvable);
            reunions.delete(reunion);
            evenement(stage, EvenementStage.SUPPRESSION_REUNION, "Suppression de la réunion " + reunionId, null, null, null);
            return null;
        });
    }

    @Override
    public List<ObservationVue> listerObservations(Long stageId) {
        stageAccessible(stageId, false);
        return observations.findByStageIdOrderByDateCreationDescIdDesc(stageId).stream().map(mapper::versVue).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ObservationVue ajouterObservation(Long stageId, ObservationDonnees donnees) {
        role(Role.ENSEIGNANT);
        donnees(donnees);
        return ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ENSEIGNANT);
            Observation observation = new Observation();
            observation.setStage(stage);
            observation.setEnseignant(stage.getEnseignant());
            observation.setType(donnees.type());
            observation.setContenu(texte(donnees.contenu()));
            observation.setDateCreation(Instant.now());
            valider(observation);
            observations.save(observation);
            evenement(stage, EvenementStage.AJOUT_OBSERVATION, "Ajout de l'observation " + observation.getId(), null, null, null);
            return mapper.versVue(observation);
        });
    }

    @Override
    public List<EtapeVue> listerEtapes(Long stageId) {
        stageAccessible(stageId, false);
        return etapes.findByStageIdOrderByOrdreAsc(stageId).stream().map(this::vue).toList();
    }

    @Override
    public List<DeclarationVue> listerDeclarations(Long stageId, Long etapeId) {
        stageAccessible(stageId, false);
        etapeDuStage(stageId, etapeId);
        return declarations.findByEtapeIdOrderByIdDesc(etapeId).stream().map(mapper::versVue).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DeclarationVue declarerAvancement(Long stageId, Long etapeId, AvancementDonnees donnees) {
        role(Role.ETUDIANT);
        donnees(donnees);
        return ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ETUDIANT);
            EtapeProgression etape = etapeDuStage(stageId, etapeId);
            entityManager.refresh(etape);
            List<EtapeProgression> liste = etapesFraiches(stageId);
            troisEtapes(liste);
            EtapeProgression premiere = liste.stream().filter(e -> e.getEtat() != EtatEtape.VALIDEE)
                    .findFirst().orElseThrow(() -> new ConflitMetierException("Toutes les étapes sont validées."));
            conflit(premiere.getId().equals(etapeId), "Seule la première étape non validée est ouverte.");
            DeclarationAvancement declaration = new DeclarationAvancement();
            declaration.setEtudiant(stage.getEtudiant());
            declaration.setDescription(texte(donnees.description()));
            declaration.setDateDeclaration(Instant.now());
            etape.ajouterDeclaration(declaration);
            valider(declaration);
            declarations.save(declaration);
            etape.setEtat(EtatEtape.SOUMISE);
            evenement(stage, EvenementStage.DECLARATION_AVANCEMENT,
                    "Déclaration " + declaration.getId() + " sur l'étape " + etapeId, null, null, null);
            return mapper.versVue(declaration);
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EtapeVue validerEtape(Long stageId, Long etapeId, Long declarationId) {
        role(Role.ENSEIGNANT);
        id(declarationId);
        return ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ENSEIGNANT);
            EtapeProgression etape = etapeDuStage(stageId, etapeId);
            entityManager.refresh(etape);
            DeclarationAvancement declaration = declarations.findByIdAndEtapeId(declarationId, etapeId)
                    .orElseThrow(this::introuvable);
            List<EtapeProgression> liste = etapesFraiches(stageId);
            troisEtapes(liste);
            conflit(etape.getEtat() == EtatEtape.SOUMISE, "L'étape n'est pas soumise.");
            conflit(liste.stream().filter(e -> e.getOrdre() < etape.getOrdre())
                    .allMatch(e -> e.getEtat() == EtatEtape.VALIDEE), "Les étapes précédentes ne sont pas validées.");
            DeclarationAvancement derniere = declarations.findFirstByEtapeIdOrderByIdDesc(etapeId)
                    .orElseThrow(() -> new ConflitMetierException("Aucune déclaration disponible."));
            conflit(derniere.getId().equals(declarationId), "Une déclaration plus récente doit être consultée.");
            etape.setDeclarationValidee(declaration);
            etape.setValidateur(stage.getEnseignant());
            etape.setDateValidation(Instant.now());
            etape.setEtat(EtatEtape.VALIDEE);
            evenement(stage, EvenementStage.VALIDATION_ETAPE,
                    "Validation de l'étape " + etapeId + " et de la déclaration " + declarationId, null, null, null);
            if (liste.stream().allMatch(e -> e.getEtat() == EtatEtape.VALIDEE)) {
                stage.setEtat(EtatStage.TERMINE);
                evenement(stage, EvenementStage.CLOTURE_STAGE, "Clôture du stage",
                        EtatStage.EN_COURS, EtatStage.TERMINE, null);
            }
            return vue(etape);
        });
    }

    @Override
    public List<LivrableVue> listerLivrables(Long stageId) {
        stageAccessible(stageId, false);
        return livrables.findByStageIdOrderByDateDepotDescIdDesc(stageId).stream().map(mapper::versVue).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LivrableVue deposerLivrable(Long stageId, LivrableDonnees donnees) {
        role(Role.ETUDIANT);
        donnees(donnees);
        return ecrire(() -> {
            Stage stage = stageSuiviVerrouille(stageId, Role.ETUDIANT);
            Livrable livrable = new Livrable();
            livrable.setStage(stage);
            livrable.setEtudiant(stage.getEtudiant());
            livrable.setTitre(texte(donnees.titre()));
            livrable.setDescription(texte(donnees.description()));
            livrable.setLien(texte(donnees.lien()));
            livrable.setDateDepot(Instant.now());
            valider(livrable);
            if (livrable.getDescription() == null && livrable.getLien() == null) {
                invalide("description", "Une description ou un lien est obligatoire.");
            }
            if (livrable.getLien() != null) {
                try {
                    URI uri = new URI(livrable.getLien());
                    if (uri.getHost() == null || (!"http".equalsIgnoreCase(uri.getScheme())
                            && !"https".equalsIgnoreCase(uri.getScheme()))) {
                        invalide("lien", "Un lien HTTP ou HTTPS absolu est nécessaire.");
                    }
                } catch (URISyntaxException ex) {
                    invalide("lien", "Le lien est invalide.");
                }
            }
            livrables.save(livrable);
            evenement(stage, EvenementStage.DEPOT_LIVRABLE, "Dépôt du livrable " + livrable.getId(), null, null, null);
            return mapper.versVue(livrable);
        });
    }

    // Les transactions sont ouvertes par les methodes publiques, jamais par ce helper.
    private <T> T ecrire(Supplier<T> travail) {
        try {
            T resultat = travail.get();
            comptes.flush();
            return resultat;
        } catch (DataIntegrityViolationException ex) {
            throw new ConflitMetierException("Une donnée est déjà utilisée ou une référence a changé.");
        } catch (ConcurrencyFailureException | LockTimeoutException | PessimisticLockException ex) {
            throw new ConflitMetierException("Une modification concurrente empêche cette opération.");
        }
    }

    private Compte role(Role... autorises) {
        Compte compte = acteurCourant.compte();
        if (!Arrays.asList(autorises).contains(compte.getRole())) {
            throw new AccesInterditException("Ce rôle ne permet pas cette opération.");
        }
        return compte;
    }

    private Stage stageAccessible(Long stageId, boolean adminAutorise) {
        role(adminAutorise ? new Role[]{Role.ADMIN, Role.ENSEIGNANT, Role.ETUDIANT}
                : new Role[]{Role.ENSEIGNANT, Role.ETUDIANT});
        Stage stage = stage(stageId);
        acces(stage, adminAutorise);
        return stage;
    }

    private void acces(Stage stage, boolean adminAutorise) {
        Compte compte = acteurCourant.compte();
        boolean autorise = adminAutorise && compte.getRole() == Role.ADMIN;
        if (compte.getRole() == Role.ETUDIANT) {
            autorise = stage.getEtudiant().getCompte().getId().equals(compte.getId());
        } else if (compte.getRole() == Role.ENSEIGNANT) {
            autorise = stage.getEnseignant() != null
                    && stage.getEnseignant().getCompte().getId().equals(compte.getId());
        }
        if (!autorise) {
            throw new AccesInterditException("Ce stage ne vous est pas accessible.");
        }
    }

    private Compte verrouillerCompte(Long compteId) {
        id(compteId);
        Compte compte = comptes.chercherPourMiseAJour(compteId).orElseThrow(this::introuvable);
        entityManager.refresh(compte);
        return compte;
    }

    private Etudiant verrouillerEtudiant(Long etudiantId) {
        Etudiant avant = etudiant(etudiantId);
        verrouillerCompte(avant.getCompte().getId());
        Etudiant etudiant = etudiants.chercherPourMiseAJour(etudiantId).orElseThrow(this::introuvable);
        entityManager.refresh(etudiant);
        return etudiant;
    }

    /** Ordre commun comptes puis etudiants puis stage, avec relecture apres attente. */
    private Stage verrouillerStage(Long stageId, Long nouvelEtudiantId, Long nouvelEnseignantId) {
        Stage avant = stage(stageId);
        Long etudiantAvant = avant.getEtudiant().getId();
        Long enseignantAvant = avant.getEnseignant() == null ? null : avant.getEnseignant().getId();
        TreeSet<Long> comptesIds = new TreeSet<>();
        TreeSet<Long> etudiantsIds = new TreeSet<>();
        comptesIds.add(avant.getEtudiant().getCompte().getId());
        etudiantsIds.add(etudiantAvant);
        if (avant.getEnseignant() != null) {
            comptesIds.add(avant.getEnseignant().getCompte().getId());
        }
        if (nouvelEtudiantId != null) {
            comptesIds.add(etudiant(nouvelEtudiantId).getCompte().getId());
            etudiantsIds.add(nouvelEtudiantId);
        }
        if (nouvelEnseignantId != null) {
            comptesIds.add(enseignant(nouvelEnseignantId).getCompte().getId());
        }
        comptesIds.forEach(this::verrouillerCompte);
        for (Long id : etudiantsIds) {
            Etudiant etudiant = etudiants.chercherPourMiseAJour(id).orElseThrow(this::introuvable);
            entityManager.refresh(etudiant);
        }
        Stage stage = stages.chercherPourMiseAJour(stageId).orElseThrow(this::introuvable);
        entityManager.refresh(stage);
        conflit(stage.getEtudiant().getId().equals(etudiantAvant)
                && Objects.equals(stage.getEnseignant() == null ? null : stage.getEnseignant().getId(), enseignantAvant),
                "Les participants du stage ont changé. Consultez de nouveau le stage.");
        acteurCourant.compte();
        return stage;
    }

    private Stage stageSuiviVerrouille(Long stageId, Role role) {
        Stage stage = verrouillerStage(stageId, null, null);
        role(role);
        acces(stage, false);
        conflit(stage.getEtat() == EtatStage.EN_COURS, "Le suivi exige un stage en cours.");
        return stage;
    }

    private Etudiant etudiant(Long id) {
        id(id);
        return etudiants.findById(id).orElseThrow(this::introuvable);
    }

    private Enseignant enseignant(Long id) {
        id(id);
        return enseignants.findById(id).orElseThrow(this::introuvable);
    }

    private Entreprise entreprise(Long id) {
        id(id);
        return entreprises.findById(id).orElseThrow(this::introuvable);
    }

    private Stage stage(Long id) {
        id(id);
        return stages.findById(id).orElseThrow(this::introuvable);
    }

    private EtapeProgression etapeDuStage(Long stageId, Long etapeId) {
        id(etapeId);
        return etapes.findByIdAndStageId(etapeId, stageId).orElseThrow(this::introuvable);
    }

    private List<EtapeProgression> etapesFraiches(Long stageId) {
        List<EtapeProgression> liste = etapes.findByStageIdOrderByOrdreAsc(stageId);
        liste.forEach(entityManager::refresh);
        return liste;
    }

    private void troisEtapes(List<EtapeProgression> liste) {
        conflit(liste.size() == 3 && liste.get(0).getOrdre() == 1
                && liste.get(1).getOrdre() == 2 && liste.get(2).getOrdre() == 3,
                "Le stage doit posséder ses trois étapes.");
    }

    private StageVue vue(Stage stage) {
        return mapper.versVue(stage, Math.toIntExact(etapes.countByStageIdAndEtat(stage.getId(), EtatEtape.VALIDEE)),
                Math.toIntExact(etapes.countByStageId(stage.getId())));
    }

    private EtapeVue vue(EtapeProgression etape) {
        Long derniere = declarations.findFirstByEtapeIdOrderByIdDesc(etape.getId())
                .map(DeclarationAvancement::getId).orElse(null);
        return mapper.versVue(etape, derniere);
    }

    private void evenement(Stage stage, EvenementStage type, String detail,
            EtatStage ancien, EtatStage nouveau, Enseignant encadrant) {
        HistoriqueStage historique = new HistoriqueStage();
        historique.setStage(stage);
        historique.setAuteur(acteurCourant.compte());
        historique.setEvenement(type);
        historique.setDateEvenement(Instant.now());
        historique.setDetail(detail);
        historique.setAncienEtat(ancien);
        historique.setNouvelEtat(nouveau);
        historique.setEncadrantAffecte(encadrant);
        historiques.save(historique);
    }

    private String auteur(Compte compte) {
        return switch (compte.getRole()) {
            case ADMIN -> "Administration";
            case ENSEIGNANT -> enseignants.findByCompteId(compte.getId())
                    .map(e -> e.getPrenom() + " " + e.getNom()).orElseThrow(this::profilIncoherent);
            case ETUDIANT -> etudiants.findByCompteId(compte.getId())
                    .map(e -> e.getPrenom() + " " + e.getNom()).orElseThrow(this::profilIncoherent);
        };
    }

    private Compte nouveauCompte(String email, String motDePasse, Role role) {
        if (motDePasse == null || motDePasse.length() < 8
                || motDePasse.getBytes(StandardCharsets.UTF_8).length > 72) {
            invalide("motDePasseInitial", "Le mot de passe doit contenir au moins 8 caractères et au plus 72 octets UTF-8.");
        }
        Compte compte = new Compte();
        compte.setEmail(email(email));
        compte.setMotDePasseHash(passwordEncoder.encode(motDePasse));
        compte.setRole(role);
        compte.setActif(true);
        valider(compte);
        conflit(!comptes.existsByEmailIgnoreCase(compte.getEmail()), "Cet e-mail est déjà utilisé.");
        return compte;
    }

    private void modifierEmail(Compte compte, String email) {
        String nouvelEmail = email(email);
        // Lecture avant setEmail, pour la meme raison que le matricule.
        boolean emailDisponible = !comptes.existsByEmailIgnoreCaseAndIdNot(nouvelEmail, compte.getId());
        compte.setEmail(nouvelEmail);
        valider(compte);
        conflit(emailDisponible, "Cet e-mail est déjà utilisé.");
    }

    private boolean matriculeDisponible(String matricule, Long id) {
        return id == null ? !etudiants.existsByMatricule(matricule)
                : !etudiants.existsByMatriculeAndIdNot(matricule, id);
    }

    private void compteProfil(Compte compte, Role attendu) {
        conflit(compte.isActif() && compte.getRole() == attendu, "Le compte du participant est inactif ou incohérent.");
        conflit(attendu != Role.ETUDIANT || enseignants.findByCompteId(compte.getId()).isEmpty(),
                "Ce compte possède un profil incompatible.");
        conflit(attendu != Role.ENSEIGNANT || etudiants.findByCompteId(compte.getId()).isEmpty(),
                "Ce compte possède un profil incompatible.");
    }

    private void disponible(Long etudiantId) {
        conflit(!stages.existsByEtudiantIdAndEtatNot(etudiantId, EtatStage.TERMINE),
                "Cet étudiant possède déjà un stage non terminé.");
    }

    private void nonTermine(Stage stage) {
        conflit(stage.getEtat() != EtatStage.TERMINE, "Le stage terminé est en lecture seule.");
    }

    private void dates(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || debut.isAfter(fin)) {
            invalide("dateFin", "La période du stage est invalide.");
        }
    }

    private void dateReunion(Stage stage, LocalDate date) {
        if (date.isBefore(stage.getDateDebut()) || date.isAfter(stage.getDateFin())) {
            invalide("dateHeure", "La réunion doit appartenir à la période du stage.");
        }
    }

    private void remplir(Etudiant e, EtudiantDonnees d) {
        e.setMatricule(texte(d.matricule()));
        e.setNom(texte(d.nom()));
        e.setPrenom(texte(d.prenom()));
        e.setClasse(texte(d.classe()));
    }

    private void remplir(Enseignant e, EnseignantDonnees d) {
        e.setNom(texte(d.nom()));
        e.setPrenom(texte(d.prenom()));
        e.setSpecialite(texte(d.specialite()));
    }

    private void remplir(Entreprise e, EntrepriseDonnees d) {
        e.setRaisonSociale(texte(d.raisonSociale()));
        e.setAdresse(texte(d.adresse()));
        e.setEmail(texte(d.email()));
        e.setTelephone(texte(d.telephone()));
    }

    private void remplir(ReunionSuivi r, ReunionDonnees d) {
        r.setDateHeure(d.dateHeure());
        r.setObjet(texte(d.objet()));
        r.setCompteRendu(texte(d.compteRendu()));
    }

    private String texte(String valeur) {
        if (valeur == null || valeur.strip().isEmpty()) {
            return null;
        }
        return valeur.strip();
    }

    private String email(String valeur) {
        String texte = texte(valeur);
        return texte == null ? null : texte.toLowerCase(Locale.ROOT);
    }

    private void valider(Object objet) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        // Les contraintes portent sur les champs de l'entite, pas sur ceux du proxy LAZY.
        validator.validate(Hibernate.unproxy(objet))
                .forEach(v -> erreurs.put(v.getPropertyPath().toString(), v.getMessage()));
        if (!erreurs.isEmpty()) {
            throw new ValidationMetierException("Certaines données sont invalides.", erreurs);
        }
    }

    private void id(Long id) {
        if (id == null || id <= 0) {
            invalide("id", "L'identifiant doit être positif.");
        }
    }

    private void donnees(Object donnees) {
        if (donnees == null) {
            invalide("donnees", "Les données sont obligatoires.");
        }
    }

    private void invalide(String champ, String message) {
        throw new ValidationMetierException("Certaines données sont invalides.", Map.of(champ, message));
    }

    private void conflit(boolean condition, String message) {
        if (!condition) {
            throw new ConflitMetierException(message);
        }
    }

    private RessourceIntrouvableException introuvable() {
        return new RessourceIntrouvableException("La ressource demandée est introuvable.");
    }

    private ConflitMetierException profilIncoherent() {
        return new ConflitMetierException("Le profil associé au compte est incohérent.");
    }
}
