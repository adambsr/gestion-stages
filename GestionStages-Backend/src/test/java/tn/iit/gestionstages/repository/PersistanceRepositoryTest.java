package tn.iit.gestionstages.repository;

import java.time.LocalDate;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tn.iit.gestionstages.model.*;
import tn.iit.gestionstages.metier.enums.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static tn.iit.gestionstages.support.DonneesPersistance.*;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:persistance;DB_CLOSE_DELAY=-1",
        showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PersistanceRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired CompteRepository comptes;
    @Autowired EtudiantRepository etudiants;
    @Autowired EnseignantRepository enseignants;
    @Autowired EntrepriseRepository entreprises;
    @Autowired StageRepository stages;
    @Autowired EtapeProgressionRepository etapes;
    @Autowired DeclarationAvancementRepository declarations;
    @Autowired ReunionSuiviRepository reunions;
    @Autowired ObservationRepository observations;
    @Autowired LivrableRepository livrables;
    @Autowired HistoriqueStageRepository historiques;

    private void recharger() {
        em.flush();
        em.clear();
    }

    @Test
    void comptesEtProfilsSontRelusAvecLeursIdentifiantsEtRoles() {
        Etudiant etudiant = etudiant(em, "profil");
        Enseignant enseignant = enseignant(em, "profil");
        Long compteId = etudiant.getCompte().getId();
        recharger();

        assertThat(etudiants.findByCompteId(compteId).orElseThrow().getMatricule()).isEqualTo("IIT-profil");
        assertThat(enseignants.findByCompteId(enseignant.getCompte().getId())).isPresent();
        Compte relu = comptes.findByEmailIgnoreCase("ETUDIANTPROFIL@EXAMPLE.TEST").orElseThrow();
        assertThat(relu.getId()).isEqualTo(compteId);
        assertThat(relu.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(relu.isActif()).isTrue();
        assertThat(comptes.existsByEmailIgnoreCase(relu.getEmail())).isTrue();
        assertThat(comptes.existsByEmailIgnoreCaseAndIdNot(relu.getEmail(), relu.getId())).isFalse();
        assertThat(comptes.existsByEmailIgnoreCaseAndIdNot(relu.getEmail(), -1L)).isTrue();
        assertThat(etudiants.existsByMatricule("IIT-profil")).isTrue();
        assertThat(etudiants.existsByMatriculeAndIdNot("IIT-profil", etudiant.getId())).isFalse();
        assertThat(etudiants.existsByMatriculeAndIdNot("IIT-profil", -1L)).isTrue();
        assertThat(comptes.findByEmailIgnoreCase("absent@example.test")).isEmpty();
        assertThat(etudiants.findByCompteId(-1L)).isEmpty();
        assertThat(enseignants.findByCompteId(-1L)).isEmpty();
    }

    @Test
    void listesDeReferentielsSontTrieesEtEntrepriseEstRecherchableSansCasse() {
        Etudiant z = etudiant(em, "z");
        z.setNom("Zouari");
        Etudiant a = etudiant(em, "a");
        a.setNom("Amri");
        Enseignant ez = enseignant(em, "z");
        ez.setNom("Zouari");
        Enseignant ea = enseignant(em, "a");
        ea.setNom("Amri");
        Entreprise b = entreprise(em, "Beta");
        Entreprise aa = entreprise(em, "Alpha");
        recharger();

        assertThat(etudiants.findAllByOrderByNomAscPrenomAscIdAsc()).extracting(Etudiant::getId)
                .containsExactly(a.getId(), z.getId());
        assertThat(enseignants.findAllByOrderByNomAscPrenomAscIdAsc()).extracting(Enseignant::getId)
                .containsExactly(ea.getId(), ez.getId());
        assertThat(entreprises.findAllByOrderByRaisonSocialeAscIdAsc()).extracting(Entreprise::getId)
                .containsExactly(aa.getId(), b.getId());
        assertThat(entreprises.findByRaisonSocialeContainingIgnoreCase("ALP")).extracting(Entreprise::getId)
                .containsExactly(aa.getId());
        assertThat(entreprises.findByRaisonSocialeContainingIgnoreCase("absente")).isEmpty();
    }

    @Test
    void stagesSontFiltresTriesEtComptesSansPerdreLesStagesSansEncadrant() {
        assertThat(stages.count()).isZero();
        assertThat(stages.countByEtat(EtatStage.TERMINE)).isZero();
        assertThat(stages.countByEnseignantIsNotNull()).isZero();

        Stage ancien = stage(em, "ancien");
        ancien.setEtat(EtatStage.TERMINE);
        ancien.setDateDebut(LocalDate.of(2027, 5, 1));
        Stage courant = stage(em, "courant");
        courant.setEtat(EtatStage.EN_COURS);
        courant.setDateDebut(LocalDate.of(2027, 2, 5));
        Stage planifie = stage(em, "planifie");
        planifie.setEtudiant(courant.getEtudiant());
        planifie.setEntreprise(courant.getEntreprise());
        planifie.setEnseignant(null);
        Stage autre = stage(em, "autre");
        autre.setEnseignant(courant.getEnseignant());
        recharger();

        assertThat(stages.findAll()).extracting(Stage::getId)
                .containsExactly(courant.getId(), autre.getId(), planifie.getId(), ancien.getId());
        assertThat(stages.findByEtudiantId(courant.getEtudiant().getId())).extracting(Stage::getId)
                .containsExactly(courant.getId(), planifie.getId());
        assertThat(stages.findByEnseignantId(courant.getEnseignant().getId())).extracting(Stage::getId)
                .containsExactly(courant.getId(), autre.getId());
        assertThat(stages.findByEtudiantId(-1L)).isEmpty();
        assertThat(stages.findByEnseignantId(-1L)).isEmpty();
        assertThat(stages.countByEtat(EtatStage.PLANIFIE)).isEqualTo(2);
        assertThat(stages.countByEtat(EtatStage.EN_COURS)).isEqualTo(1);
        assertThat(stages.countByEtat(EtatStage.TERMINE)).isEqualTo(1);
        assertThat(stages.countByEnseignantIsNotNull()).isEqualTo(3);
        assertThat(stages.existsByEtudiantId(courant.getEtudiant().getId())).isTrue();
        assertThat(stages.existsByEntrepriseId(courant.getEntreprise().getId())).isTrue();
        assertThat(stages.existsByEnseignantId(courant.getEnseignant().getId())).isTrue();
        assertThat(stages.existsByEtudiantIdAndEtatNot(ancien.getEtudiant().getId(), EtatStage.TERMINE)).isFalse();
        assertThat(stages.existsByEtudiantIdAndEtatNot(courant.getEtudiant().getId(), EtatStage.TERMINE)).isTrue();
        assertThat(stages.existsByEnseignantIdAndEtatNot(ancien.getEnseignant().getId(), EtatStage.TERMINE)).isFalse();
        assertThat(stages.existsByEnseignantIdAndEtatNot(courant.getEnseignant().getId(), EtatStage.TERMINE)).isTrue();
    }

    @Test
    void etapesEtDeclarationsConserventOrdreRevisionsEtVersionValidee() {
        Stage stage = stage(em, "progression");
        EtapeProgression trois = etape(em, stage, 3);
        EtapeProgression un = etape(em, stage, 1);
        EtapeProgression deux = etape(em, stage, 2);
        DeclarationAvancement v1 = declaration(em, un, "Version initiale");
        DeclarationAvancement v2 = declaration(em, un, "Version corrigée");
        un.setEtat(EtatEtape.VALIDEE);
        un.setDeclarationValidee(v2);
        un.setValidateur(stage.getEnseignant());
        un.setDateValidation(DATE);
        recharger();

        assertThat(etapes.findByStageIdOrderByOrdreAsc(stage.getId())).extracting(EtapeProgression::getId)
                .containsExactly(un.getId(), deux.getId(), trois.getId());
        assertThat(stages.findById(stage.getId()).orElseThrow().getEtapes())
                .extracting(EtapeProgression::getOrdre).containsExactly(1, 2, 3);
        assertThat(etapes.countByStageId(stage.getId())).isEqualTo(3);
        assertThat(etapes.countByStageIdAndEtat(stage.getId(), EtatEtape.VALIDEE)).isEqualTo(1);
        assertThat(etapes.findByIdAndStageId(un.getId(), -1L)).isEmpty();
        assertThat(etapes.findByIdAndStageId(un.getId(), stage.getId())).isPresent();
        EtapeProgression relue = etapes.findById(un.getId()).orElseThrow();
        assertThat(relue.getDeclarationValidee().getId()).isEqualTo(v2.getId());
        assertThat(relue.getDateValidation()).isEqualTo(DATE);
        assertThat(relue.getDeclarations()).extracting(DeclarationAvancement::getId)
                .containsExactly(v2.getId(), v1.getId());
        assertThat(etapes.findById(deux.getId()).orElseThrow().getDeclarationValidee()).isNull();
        assertThat(declarations.findByEtapeIdOrderByIdDesc(un.getId()))
                .extracting(DeclarationAvancement::getDescription)
                .containsExactly("Version corrigée", "Version initiale");
        assertThat(declarations.findFirstByEtapeIdOrderByIdDesc(un.getId()).orElseThrow().getId())
                .isEqualTo(v2.getId());
        assertThat(declarations.findFirstByEtapeIdOrderByIdDesc(deux.getId())).isEmpty();
        assertThat(declarations.findByIdAndEtapeId(v2.getId(), deux.getId())).isEmpty();
        assertThat(declarations.findByIdAndEtapeId(v2.getId(), un.getId())).isPresent();
        assertThat(declarations.existsByEtudiantId(stage.getEtudiant().getId())).isTrue();
        assertThat(etapes.existsByValidateurId(stage.getEnseignant().getId())).isTrue();
    }

    @Test
    void suiviEstReluAvecSesAuteursDatesEtOrdres() {
        Stage s = stage(em, "suivi");
        ReunionSuivi r1 = reunion(em, s, "Première réunion");
        ReunionSuivi r2 = reunion(em, s, "Deuxième réunion");
        ReunionSuivi r3 = reunion(em, s, "Réunion précédente");
        r3.setDateHeure(r1.getDateHeure().minusDays(1));
        Observation o1 = observation(em, s, "Observation");
        o1.setType(TypeObservation.OBSERVATION);
        Observation o2 = observation(em, s, "Recommandation");
        Observation o3 = observation(em, s, "Ancien retour");
        o3.setDateCreation(DATE.minusSeconds(3600));
        Livrable l1 = livrable(em, s, "Description");
        Livrable l2 = livrable(em, s, "Lien");
        l2.setDescription(null);
        l2.setLien("https://example.org/rapport.pdf");
        Livrable l3 = livrable(em, s, "Ancien livrable");
        l3.setDateDepot(DATE.minusSeconds(3600));
        HistoriqueStage h1 = historique(em, s);
        h1.setAncienEtat(null);
        h1.setNouvelEtat(EtatStage.PLANIFIE);
        HistoriqueStage h2 = historique(em, s);
        h2.setEvenement(EvenementStage.DEMARRAGE);
        h2.setAncienEtat(EtatStage.PLANIFIE);
        h2.setNouvelEtat(EtatStage.EN_COURS);
        HistoriqueStage h3 = historique(em, s);
        h3.setDateEvenement(DATE.minusSeconds(3600));
        recharger();

        assertThat(reunions.findByStageIdOrderByDateHeureAscIdAsc(s.getId())).extracting(ReunionSuivi::getId)
                .containsExactly(r3.getId(), r1.getId(), r2.getId());
        assertThat(reunions.findByIdAndStageId(r1.getId(), -1L)).isEmpty();
        assertThat(reunions.findByIdAndStageId(r1.getId(), s.getId()).orElseThrow().getCompteRendu()).isNull();
        assertThat(observations.findByStageIdOrderByDateCreationDescIdDesc(s.getId()))
                .extracting(Observation::getId).containsExactly(o2.getId(), o1.getId(), o3.getId());
        assertThat(observations.findById(o1.getId()).orElseThrow().getType()).isEqualTo(TypeObservation.OBSERVATION);
        assertThat(livrables.findByStageIdOrderByDateDepotDescIdDesc(s.getId())).extracting(Livrable::getId)
                .containsExactly(l2.getId(), l1.getId(), l3.getId());
        assertThat(livrables.findById(l2.getId()).orElseThrow().getDescription()).isNull();
        assertThat(historiques.findByStageIdOrderByDateEvenementDescIdDesc(s.getId()))
                .extracting(HistoriqueStage::getId).containsExactly(h2.getId(), h1.getId(), h3.getId());
        assertThat(historiques.findById(h2.getId()).orElseThrow().getDateEvenement()).isEqualTo(DATE);
        assertThat(historiques.findById(h1.getId()).orElseThrow().getAncienEtat()).isNull();
        assertThat(reunions.existsByEnseignantId(s.getEnseignant().getId())).isTrue();
        assertThat(observations.existsByEnseignantId(s.getEnseignant().getId())).isTrue();
        assertThat(livrables.existsByEtudiantId(s.getEtudiant().getId())).isTrue();
        assertThat(historiques.existsByAuteurId(s.getEnseignant().getCompte().getId())).isTrue();
    }

    @Test
    void reaffectationNeChangeNiCreateurNiValidateurNiReferenceHistorique() {
        Stage s = stage(em, "reaffectation");
        Long ancienId = s.getEnseignant().getId();
        ReunionSuivi r = reunion(em, s, "Réunion existante");
        Observation o = observation(em, s, "Conseil existant");
        HistoriqueStage h = historique(em, s);
        EtapeProgression e = etape(em, s, 1);
        DeclarationAvancement d = declaration(em, e, "Travail terminé");
        e.setValidateur(s.getEnseignant());
        e.setDeclarationValidee(d);
        e.setDateValidation(DATE);
        e.setEtat(EtatEtape.VALIDEE);
        Enseignant nouveau = enseignant(em, "nouveau");
        s.setEnseignant(nouveau);
        recharger();

        assertThat(stages.findById(s.getId()).orElseThrow().getEnseignant().getId()).isEqualTo(nouveau.getId());
        assertThat(reunions.findById(r.getId()).orElseThrow().getEnseignant().getId()).isEqualTo(ancienId);
        assertThat(observations.findById(o.getId()).orElseThrow().getEnseignant().getId()).isEqualTo(ancienId);
        assertThat(etapes.findById(e.getId()).orElseThrow().getValidateur().getId()).isEqualTo(ancienId);
        assertThat(historiques.findById(h.getId()).orElseThrow().getEncadrantAffecte().getId()).isEqualTo(ancienId);
        assertThat(historiques.existsByEncadrantAffecteId(ancienId)).isTrue();
        assertThat(stages.existsByEnseignantId(ancienId)).isFalse();
    }

    @Test
    void suppressionDUnEnfantNeSupprimePasSesParents() {
        Stage s = stage(em, "suppression");
        ReunionSuivi r = reunion(em, s, "A supprimer");
        Long compteId = s.getEnseignant().getCompte().getId();
        reunions.delete(r);
        recharger();
        assertThat(reunions.findById(r.getId())).isEmpty();
        assertThat(stages.findById(s.getId())).isPresent();
        assertThat(enseignants.findById(s.getEnseignant().getId())).isPresent();
        assertThat(comptes.findById(compteId)).isPresent();
    }

    @Test
    void retraitDeLaCollectionInverseNeSupprimePasUneDeclaration() {
        Stage s = stage(em, "collection");
        EtapeProgression e = etape(em, s, 1);
        DeclarationAvancement d = declaration(em, e, "A conserver");
        em.flush();
        e.getDeclarations().clear();
        recharger();
        assertThat(declarations.findById(d.getId())).isPresent();
        assertThat(etapes.findById(e.getId()).orElseThrow().getDeclarations()).hasSize(1);
    }

    @Test
    void suppressionExpliciteDUnePlanificationVidePreserveLesReferentiels() {
        Stage s = stage(em, "planification");
        etape(em, s, 1);
        etape(em, s, 2);
        etape(em, s, 3);
        HistoriqueStage h = historique(em, s);
        Long etudiantId = s.getEtudiant().getId();
        Long entrepriseId = s.getEntreprise().getId();
        Long enseignantId = s.getEnseignant().getId();
        em.flush();
        historiques.delete(h);
        etapes.deleteAll(etapes.findByStageIdOrderByOrdreAsc(s.getId()));
        em.flush();
        stages.delete(s);
        recharger();
        assertThat(stages.findById(s.getId())).isEmpty();
        assertThat(etudiants.findById(etudiantId)).isPresent();
        assertThat(entreprises.findById(entrepriseId)).isPresent();
        assertThat(enseignants.findById(enseignantId)).isPresent();
    }

    @Test
    void recherchesVerrouilleesFonctionnentDansLaTransaction() {
        Stage s = stage(em, "verrou");
        recharger();
        assertThat(stages.chercherPourMiseAJour(s.getId())).isPresent();
        assertThat(etudiants.chercherPourMiseAJour(s.getEtudiant().getId())).isPresent();
        assertThat(stages.chercherPourMiseAJour(-1L)).isEmpty();
        assertThat(etudiants.chercherPourMiseAJour(-1L)).isEmpty();
    }

    @Test
    void doublonDOrdreEstRefuseParLaBase() {
        Stage s = stage(em, "ordre");
        etape(em, s, 1);
        em.flush();
        assertThatThrownBy(() -> etapes.saveAndFlush(nouvelleEtape(s, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private EtapeProgression nouvelleEtape(Stage s, int ordre) {
        EtapeProgression e = new EtapeProgression();
        e.setStage(s);
        e.setOrdre(ordre);
        e.setLibelle("Autre étape");
        e.setEtat(EtatEtape.A_FAIRE);
        return e;
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "matricule", "compte_etudiant", "compte_enseignant",
            "fk_entreprise", "fk_ancien_encadrant", "fk_compte", "null_sujet", "sujet_trop_long",
            "fk_inexistante", "declaration_validee_unique"})
    void contraintesSqlSontEffectivesIndependammentDeLaValidationJava(String cas) {
        Stage s = stage(em, "contrainte");
        historique(em, s);
        etudiant(em, "autre");
        enseignant(em, "autre");
        EtapeProgression e1 = etape(em, s, 1);
        EtapeProgression e2 = etape(em, s, 2);
        DeclarationAvancement d = declaration(em, e1, "Déclaration");
        e1.setDeclarationValidee(d);
        em.flush();
        Map<String, Runnable> operations = Map.ofEntries(
                Map.entry("email", () -> jdbc.update("update compte set email = ? where id = ?",
                        s.getEtudiant().getCompte().getEmail(), s.getEnseignant().getCompte().getId())),
                Map.entry("matricule", () -> jdbc.update("update etudiant set matricule = ? where id <> ?",
                        s.getEtudiant().getMatricule(), s.getEtudiant().getId())),
                Map.entry("compte_etudiant", () -> jdbc.update("update etudiant set compte_id = ? where id <> ?",
                        s.getEtudiant().getCompte().getId(), s.getEtudiant().getId())),
                Map.entry("compte_enseignant", () -> jdbc.update("update enseignant set compte_id = ? where id <> ?",
                        s.getEnseignant().getCompte().getId(), s.getEnseignant().getId())),
                Map.entry("fk_entreprise", () -> jdbc.update("delete from entreprise where id = ?", s.getEntreprise().getId())),
                Map.entry("fk_compte", () -> jdbc.update("delete from compte where id = ?", s.getEtudiant().getCompte().getId())),
                Map.entry("fk_ancien_encadrant", () -> {
                    jdbc.update("update stage set enseignant_id = null where id = ?", s.getId());
                    jdbc.update("delete from enseignant where id = ?", s.getEnseignant().getId());
                }),
                Map.entry("null_sujet", () -> jdbc.update("update stage set sujet = null where id = ?", s.getId())),
                Map.entry("sujet_trop_long", () -> jdbc.update("update stage set sujet = ? where id = ?", "x".repeat(201), s.getId())),
                Map.entry("fk_inexistante", () -> jdbc.update("update stage set entreprise_id = -1 where id = ?", s.getId())),
                Map.entry("declaration_validee_unique", () -> jdbc.update(
                        "update etape_progression set declaration_validee_id = ? where id = ?", d.getId(), e2.getId())));
        if (cas.equals("sujet_trop_long")) {
            // MariaDB et H2 traduisent differemment le SQLSTATE 22001 (longueur de texte).
            Throwable erreur = org.assertj.core.api.Assertions.catchThrowable(() -> operations.get(cas).run());
            assertThat(erreur).isInstanceOf(org.springframework.dao.DataAccessException.class);
            assertThat(org.springframework.core.NestedExceptionUtils.getMostSpecificCause(erreur))
                    .isInstanceOfSatisfying(java.sql.SQLException.class,
                            cause -> assertThat(cause.getSQLState()).isEqualTo("22001"));
        } else {
            assertThatThrownBy(() -> operations.get(cas).run()).isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"nom_vide", "email_invalide", "compte_absent", "ordre_zero", "ordre_quatre",
            "sujet_court", "sujet_long", "description_longue", "date_absente"})
    void validationJakartaRefuseLesChampsInvalides(String cas) {
        Stage s = stage(em, "validation");
        EtapeProgression e = etape(em, s, 1);
        DeclarationAvancement d = declaration(em, e, "Description");
        em.flush();
        Map<String, Runnable> modifications = Map.of(
                "nom_vide", () -> s.getEtudiant().setNom(" "),
                "email_invalide", () -> s.getEtudiant().getCompte().setEmail("invalide"),
                "compte_absent", () -> s.getEtudiant().setCompte(null),
                "ordre_zero", () -> e.setOrdre(0),
                "ordre_quatre", () -> e.setOrdre(4),
                "sujet_court", () -> s.setSujet("ab"),
                "sujet_long", () -> s.setSujet("x".repeat(201)),
                "description_longue", () -> d.setDescription("x".repeat(4001)),
                "date_absente", () -> d.setDateDeclaration(null));
        modifications.get(cas).run();
        assertThatThrownBy(() -> em.flush()).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void bornesDeLongueurEtTextesAccentesSontConserves() {
        Stage s = stage(em, "bornes");
        s.setSujet("x".repeat(200));
        s.getEtudiant().setNom("x".repeat(80));
        EtapeProgression e = etape(em, s, 1);
        DeclarationAvancement d = declaration(em, e, "é".repeat(4000));
        recharger();
        assertThat(declarations.findById(d.getId()).orElseThrow().getDescription()).isEqualTo("é".repeat(4000));
        assertThat(stages.findById(s.getId()).orElseThrow().getSujet()).hasSize(200);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollbackAnnuleUnEnsembleDEcritures() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        Long[] ids = new Long[2];
        tx.executeWithoutResult(status -> {
            Compte compte = new Compte();
            compte.setEmail("rollback@example.test");
            compte.setMotDePasseHash("hash-test");
            compte.setRole(Role.ETUDIANT);
            compte.setActif(true);
            entityManager.persist(compte);
            Etudiant etudiant = new Etudiant();
            etudiant.setCompte(compte);
            etudiant.setMatricule("ROLLBACK");
            etudiant.setNom("Nom");
            etudiant.setPrenom("Prenom");
            etudiant.setClasse("GL3");
            entityManager.persist(etudiant);
            entityManager.flush();
            ids[0] = compte.getId();
            ids[1] = etudiant.getId();
            status.setRollbackOnly();
        });
        tx.executeWithoutResult(status -> {
            assertThat(entityManager.find(Compte.class, ids[0])).isNull();
            assertThat(entityManager.find(Etudiant.class, ids[1])).isNull();
        });
    }
}
