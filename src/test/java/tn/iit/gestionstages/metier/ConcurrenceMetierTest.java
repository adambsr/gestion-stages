package tn.iit.gestionstages.metier;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.*;
import tn.iit.gestionstages.metier.exception.*;
import tn.iit.gestionstages.support.MetierTestSupport;

import static org.assertj.core.api.Assertions.*;

class ConcurrenceMetierTest extends MetierTestSupport {

    record Resultat(Throwable erreur) {
        boolean reussi() {
            return erreur == null;
        }
    }

    private List<Resultat> simultanement(Long acteurA, Runnable travailA, Long acteurB, Runnable travailB) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch prets = new CountDownLatch(2);
        CountDownLatch depart = new CountDownLatch(1);
        try {
            Future<Resultat> a = executor.submit(tache(acteurA, travailA, prets, depart));
            Future<Resultat> b = executor.submit(tache(acteurB, travailB, prets, depart));
            assertThat(prets.await(10, TimeUnit.SECONDS)).isTrue();
            depart.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            depart.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    private Callable<Resultat> tache(Long acteur, Runnable travail, CountDownLatch prets, CountDownLatch depart) {
        return () -> {
            try {
                connecter(acteur);
                prets.countDown();
                if (!depart.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Départ concurrent non reçu.");
                }
                travail.run();
                return new Resultat(null);
            } catch (RuntimeException ex) {
                return new Resultat(ex);
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
    }

    private void unSuccesUnConflit(List<Resultat> resultats) {
        assertThat(resultats.stream().filter(Resultat::reussi).count()).isEqualTo(1);
        assertThat(resultats.stream().filter(r -> !r.reussi()).map(Resultat::erreur).toList())
                .hasSize(1).allMatch(e -> e instanceof ConflitMetierException);
    }

    @Test
    void deuxCreationsNeProduisentQuUnStageEtTroisEtapes() throws Exception {
        EtudiantVue etudiant = ajouterEtudiant("concurrent");
        EntrepriseVue entreprise = ajouterEntreprise("Entreprise");
        StageDonnees donnees = stageDonnees(etudiant.id(), entreprise.id());
        List<Resultat> resultats = simultanement(adminId, () -> metier.creerStage(donnees),
                adminId, () -> metier.creerStage(donnees));
        unSuccesUnConflit(resultats);
        assertThat(stages.count()).isEqualTo(1);
        assertThat(etapes.count()).isEqualTo(3);
        assertThat(historiques.count()).isEqualTo(1);
    }

    @Test
    void creationEtTransfertNeDonnentPasDeuxStagesOuvertsAuMemeEtudiant() throws Exception {
        Scenario s = scenario(false);
        EtudiantVue cible = ajouterEtudiant("cible");
        StageDonnees donnees = stageDonnees(cible.id(), s.entreprise().id());
        List<Resultat> resultats = simultanement(adminId, () -> metier.creerStage(donnees),
                adminId, () -> metier.modifierStage(s.stage().id(), donnees));
        unSuccesUnConflit(resultats);
        assertThat(stages.findByEtudiantId(cible.id())).hasSize(1);
    }

    @Test
    void deuxValidationsNeProduisentQuUneDecision() throws Exception {
        Scenario s = scenario(true);
        Long etape = premiereEtape(s);
        DeclarationVue d = metier.declarerAvancement(s.stage().id(), etape, new AvancementDonnees("Travail"));
        List<Resultat> resultats = simultanement(s.enseignant().compteId(),
                () -> metier.validerEtape(s.stage().id(), etape, d.id()),
                s.enseignant().compteId(), () -> metier.validerEtape(s.stage().id(), etape, d.id()));
        unSuccesUnConflit(resultats);
        assertThat(historiques.findByStageIdOrderByDateEvenementDescIdDesc(s.stage().id()).stream()
                .filter(h -> h.getEvenement() == EvenementStage.VALIDATION_ETAPE).count()).isEqualTo(1);
    }

    @Test
    void revisionEtValidationRespectentLaVersionConsultee() throws Exception {
        Scenario s = scenario(true);
        Long etape = premiereEtape(s);
        DeclarationVue d = metier.declarerAvancement(s.stage().id(), etape, new AvancementDonnees("Version 1"));
        List<Resultat> resultats = simultanement(s.etudiant().compteId(),
                () -> metier.declarerAvancement(s.stage().id(), etape, new AvancementDonnees("Version 2")),
                s.enseignant().compteId(), () -> metier.validerEtape(s.stage().id(), etape, d.id()));
        unSuccesUnConflit(resultats);
        connecter(s.etudiant().compteId());
        EtapeVue relue = metier.listerEtapes(s.stage().id()).get(0);
        if (resultats.get(0).reussi()) {
            assertThat(relue.etat()).isEqualTo(EtatEtape.SOUMISE);
            assertThat(relue.derniereDeclarationId()).isNotEqualTo(d.id());
            assertThat(relue.declarationValideeId()).isNull();
            assertThat(declarations.findByEtapeIdOrderByIdDesc(etape)).hasSize(2);
        } else {
            assertThat(relue.etat()).isEqualTo(EtatEtape.VALIDEE);
            assertThat(relue.declarationValideeId()).isEqualTo(d.id());
            assertThat(declarations.findByEtapeIdOrderByIdDesc(etape)).hasSize(1);
        }
    }

    @Test
    void reaffectationEtAncienEncadrantRestentCoherents() throws Exception {
        Scenario s = scenario(true);
        EnseignantVue nouveau = ajouterEnseignant("nouveau");
        List<Resultat> resultats = simultanement(adminId,
                () -> metier.affecterEncadrant(s.stage().id(), nouveau.id()),
                s.enseignant().compteId(), () -> metier.ajouterObservation(s.stage().id(),
                        new ObservationDonnees(TypeObservation.OBSERVATION, "Retour concurrent")));
        assertThat(resultats.get(0).erreur()).isNull();
        if (!resultats.get(1).reussi()) {
            assertThat(resultats.get(1).erreur()).isInstanceOfAny(ConflitMetierException.class, AccesInterditException.class);
        }
        connecter(s.enseignant().compteId());
        assertThatThrownBy(() -> metier.ajouterObservation(s.stage().id(),
                new ObservationDonnees(TypeObservation.OBSERVATION, "Après transfert")))
                .isInstanceOf(AccesInterditException.class);
        connecter(nouveau.compteId());
        assertThat(metier.listerObservations(s.stage().id())).allMatch(o -> o.enseignantId().equals(s.enseignant().id()));
    }

    @Test
    void desactivationEtAffectationNeLaissentPasUnEncadrantInactifAffecte() throws Exception {
        Scenario s = scenario(false);
        EnseignantVue cible = ajouterEnseignant("cible");
        List<Resultat> resultats = simultanement(adminId,
                () -> metier.definirActivationCompte(cible.compteId(), false),
                adminId, () -> metier.affecterEncadrant(s.stage().id(), cible.id()));
        unSuccesUnConflit(resultats);
        StageVue stage = metier.consulterStage(s.stage().id());
        if (stage.enseignantId().equals(cible.id())) {
            assertThat(comptes.findById(cible.compteId()).orElseThrow().isActif()).isTrue();
        } else {
            assertThat(comptes.findById(cible.compteId()).orElseThrow().isActif()).isFalse();
        }
    }

    @Test
    void deuxProfilsDeMemeEmailNeLaissentPasDeCompteOrphelin() throws Exception {
        List<Resultat> resultats = simultanement(adminId,
                () -> metier.ajouterEtudiant(new EtudiantDonnees("CONCURRENT", "Nom", "Prenom",
                        "commun@example.test", "GL3"), MOT_DE_PASSE),
                adminId, () -> metier.ajouterEnseignant(new EnseignantDonnees("Nom", "Prenom",
                        "commun@example.test", "GL"), MOT_DE_PASSE));
        unSuccesUnConflit(resultats);
        assertThat(comptes.count()).isEqualTo(2);
        assertThat(etudiants.count() + enseignants.count()).isEqualTo(1);
    }

    @Test
    void deuxEtudiantsDistinctsPeuventRecevoirLeurStage() throws Exception {
        EtudiantVue a = ajouterEtudiant("a");
        EtudiantVue b = ajouterEtudiant("b");
        EntrepriseVue entreprise = ajouterEntreprise("Entreprise commune");
        List<Resultat> resultats = simultanement(adminId,
                () -> metier.creerStage(stageDonnees(a.id(), entreprise.id())),
                adminId, () -> metier.creerStage(stageDonnees(b.id(), entreprise.id())));
        assertThat(resultats).allMatch(Resultat::reussi);
        assertThat(stages.count()).isEqualTo(2);
        assertThat(etapes.count()).isEqualTo(6);
    }
}
