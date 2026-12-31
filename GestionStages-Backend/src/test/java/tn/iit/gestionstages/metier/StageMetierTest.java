package tn.iit.gestionstages.metier;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.*;
import tn.iit.gestionstages.metier.exception.*;
import tn.iit.gestionstages.support.MetierTestSupport;

import static org.assertj.core.api.Assertions.*;

class StageMetierTest extends MetierTestSupport {

    static Stream<Method> operations() {
        return Arrays.stream(StageMetierI.class.getDeclaredMethods()).sorted(java.util.Comparator.comparing(Method::getName));
    }

    static Set<Role> roles(String nom) {
        if (Set.of("consulterMonCompte", "consulterStage", "getEtat", "consulterHistorique").contains(nom)) {
            return Set.of(Role.values());
        }
        if (Set.of("listerReunions", "listerObservations", "listerEtapes", "listerDeclarations", "listerLivrables").contains(nom)) {
            return Set.of(Role.ENSEIGNANT, Role.ETUDIANT);
        }
        if (Set.of("listerStagesEncadres", "ajouterReunion", "modifierReunion", "supprimerReunion",
                "ajouterObservation", "validerEtape").contains(nom)) {
            return Set.of(Role.ENSEIGNANT);
        }
        if (Set.of("listerMesStages", "declarerAvancement", "deposerLivrable").contains(nom)) {
            return Set.of(Role.ETUDIANT);
        }
        return Set.of(Role.ADMIN);
    }

    static Stream<Arguments> operationsInterdites() {
        return operations().flatMap(m -> Arrays.stream(Role.values()).filter(r -> !roles(m.getName()).contains(r))
                .map(r -> Arguments.of(m, r)));
    }

    private void invoquer(Method methode) throws Throwable {
        Object[] arguments = Arrays.stream(methode.getParameterTypes()).map(t ->
                t == Long.class ? 1L : t == boolean.class ? false : t == String.class ? MOT_DE_PASSE : null).toArray();
        try {
            methode.invoke(metier, arguments);
        } catch (InvocationTargetException ex) {
            throw ex.getCause();
        }
    }

    @ParameterizedTest(name = "sans contexte {0}")
    @MethodSource("operations")
    void toutesLesOperationsExigentUneIdentite(Method methode) {
        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> invoquer(methode)).isInstanceOf(AccesInterditException.class);
    }

    @ParameterizedTest(name = "{0} refuse {1}")
    @MethodSource("operationsInterdites")
    void rolesSontControlesPourChaqueOperation(Method methode, Role role) {
        Long compte = compteFixture(role, "role-" + role.name().toLowerCase() + "@example.test");
        connecter(compte);
        assertThatThrownBy(() -> invoquer(methode)).isInstanceOf(AccesInterditException.class);
    }

    @Test
    void contextesAnonymeEtPrincipalIncompatibleSontRefuses() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "test", "anonymous", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        assertThatThrownBy(metier::consulterMonCompte).isInstanceOf(AccesInterditException.class);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@example.test", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        assertThatThrownBy(metier::consulterMonCompte).isInstanceOf(AccesInterditException.class);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@example.test", MOT_DE_PASSE));
        assertThatThrownBy(metier::consulterMonCompte).isInstanceOf(AccesInterditException.class);
    }

    @Test
    void identiteEstStableEtRoleActivationSontRelusEnBase() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        jdbc.update("update compte set email = ? where id = ?", "nouvel-admin@example.test", adminId);
        assertThat(metier.consulterMonCompte().email()).isEqualTo("nouvel-admin@example.test");
        assertThat(authentication.getName()).isEqualTo("admin@example.test");
        jdbc.update("update compte set role = 'ETUDIANT' where id = ?", adminId);
        assertThatThrownBy(metier::listerEtudiants).isInstanceOf(AccesInterditException.class);
        jdbc.update("update compte set actif = false where id = ?", adminId);
        assertThatThrownBy(metier::consulterMonCompte).isInstanceOf(AccesInterditException.class);
        jdbc.update("delete from compte where id = ?", adminId);
        assertThatThrownBy(metier::consulterMonCompte).isInstanceOf(AccesInterditException.class);
    }

    @Test
    void listesVidesEtStatistiquesInitiales() {
        assertThat(metier.listerEtudiants()).isEmpty();
        assertThat(metier.listerEnseignants()).isEmpty();
        assertThat(metier.listerEntreprises()).isEmpty();
        assertThat(metier.listerStages()).isEmpty();
        assertThat(metier.consulterStatistiques()).isEqualTo(new StatistiquesStages(0, 0, 0, 0, 0, 0));
    }

    @Test
    void crudReferentielsNettoieLesTextesEtPreserveLesHashes() {
        EtudiantVue e = metier.ajouterEtudiant(new EtudiantDonnees("  MAT  ", " Nom ", " Prenom ",
                " ETUDIANT@EXAMPLE.TEST ", " GL3 "), MOT_DE_PASSE);
        assertThat(e.matricule()).isEqualTo("MAT");
        assertThat(e.email()).isEqualTo("etudiant@example.test");
        assertThat(e.nom()).isEqualTo("Nom");
        String hash = comptes.findById(e.compteId()).orElseThrow().getMotDePasseHash();
        assertThat(hash).isNotEqualTo(MOT_DE_PASSE);
        assertThat(encoder.matches(MOT_DE_PASSE, hash)).isTrue();
        assertThat(encoder.matches("autre-mot-de-passe", hash)).isFalse();
        EnseignantVue enseignant = ajouterEnseignant("prof");
        assertThat(comptes.findById(enseignant.compteId()).orElseThrow().getMotDePasseHash()).isNotEqualTo(hash);
        assertThat(metier.consulterEtudiant(e.id())).isEqualTo(e);
        assertThat(metier.consulterEnseignant(enseignant.id())).isEqualTo(enseignant);
        e = metier.modifierEtudiant(e.id(), new EtudiantDonnees("MAT2", "Autre", "Prenom",
                "change@example.test", "GL4"));
        assertThat(e.matricule()).isEqualTo("MAT2");
        assertThat(comptes.findById(e.compteId()).orElseThrow().getMotDePasseHash()).isEqualTo(hash);
        String hashProf = comptes.findById(enseignant.compteId()).orElseThrow().getMotDePasseHash();
        enseignant = metier.modifierEnseignant(enseignant.id(),
                new EnseignantDonnees("Nom prof", "Prenom", "prof2@example.test", "Reseaux"));
        assertThat(enseignant.specialite()).isEqualTo("Reseaux");
        assertThat(comptes.findById(enseignant.compteId()).orElseThrow().getMotDePasseHash()).isEqualTo(hashProf);
        EntrepriseVue entreprise = metier.ajouterEntreprise(new EntrepriseDonnees(" Societe ", " ", null, " "));
        assertThat(entreprise.adresse()).isNull();
        assertThat(entreprise.telephone()).isNull();
        entreprise = metier.modifierEntreprise(entreprise.id(), new EntrepriseDonnees(
                "Nouvelle societe", " Sfax ", "contact@example.test", "+21612345678"));
        assertThat(metier.consulterEntreprise(entreprise.id())).isEqualTo(entreprise);
        assertThat(metier.listerEtudiants()).hasSize(1);
        assertThat(metier.listerEnseignants()).hasSize(1);
        assertThat(metier.listerEntreprises()).hasSize(1);
        metier.definirActivationCompte(e.compteId(), false);
        assertThat(metier.consulterEtudiant(e.id()).actif()).isFalse();
        metier.definirActivationCompte(e.compteId(), true);
        metier.definirActivationCompte(enseignant.compteId(), false);
        metier.definirActivationCompte(enseignant.compteId(), true);
        metier.supprimerEtudiant(e.id());
        metier.supprimerEnseignant(enseignant.id());
        metier.supprimerEntreprise(entreprise.id());
        assertThat(comptes.count()).isEqualTo(1);
        assertThat(metier.listerEtudiants()).isEmpty();
        assertThat(metier.listerEnseignants()).isEmpty();
        assertThat(metier.listerEntreprises()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"court", "ééééééé", "ééééééééééééééééééééééééééééééééééééé"})
    void motsDePasseInvalidesNeCreentAucunCompte(String motDePasse) {
        assertThatThrownBy(() -> metier.ajouterEtudiant(new EtudiantDonnees(
                "MAT", "Nom", "Prenom", "e@example.test", "GL3"), motDePasse))
                .isInstanceOf(ValidationMetierException.class);
        assertThat(comptes.count()).isEqualTo(1);
        assertThat(etudiants.count()).isZero();
    }

    @Test
    void limitesDeMotDePasseEtEspacesSontRespectes() {
        EtudiantVue e = metier.ajouterEtudiant(new EtudiantDonnees("MAT", "Nom", "Prenom",
                "e@example.test", "GL3"), " abcd1234 ");
        assertThat(encoder.matches(" abcd1234 ", comptes.findById(e.compteId()).orElseThrow().getMotDePasseHash())).isTrue();
        EnseignantVue p = metier.ajouterEnseignant(new EnseignantDonnees("Nom", "Prenom",
                "p@example.test", "Specialite"), "é".repeat(36));
        assertThat(encoder.matches("é".repeat(36), comptes.findById(p.compteId()).orElseThrow().getMotDePasseHash())).isTrue();
    }

    @Test
    void doublonsEtValidationNeLaissentPasDEcrituresPartielles() {
        EtudiantVue e = ajouterEtudiant("unique");
        assertThatThrownBy(() -> ajouterEnseignant("unique")).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.ajouterEtudiant(new EtudiantDonnees("IIT-unique", "Nom",
                "Prenom", "autre@example.test", "GL3"), MOT_DE_PASSE)).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.modifierEtudiant(e.id(), new EtudiantDonnees("AUTRE", "",
                "Prenom", "modifie@example.test", "GL3"))).isInstanceOf(ValidationMetierException.class);
        assertThat(metier.consulterEtudiant(e.id())).isEqualTo(e);
        assertThat(comptes.count()).isEqualTo(2);
        assertThat(enseignants.count()).isZero();
        EnseignantVue professeur = ajouterEnseignant("validation-prof");
        assertThatThrownBy(() -> metier.modifierEnseignant(professeur.id(), new EnseignantDonnees(
                "", "Prenom", "modifie-prof@example.test", "GL")))
                .isInstanceOf(ValidationMetierException.class);
        assertThat(metier.consulterEnseignant(professeur.id())).isEqualTo(professeur);
        assertThatThrownBy(() -> metier.ajouterEntreprise(new EntrepriseDonnees("", null, null, null)))
                .isInstanceOf(ValidationMetierException.class);
        assertThatThrownBy(() -> metier.consulterEntreprise(-1L)).isInstanceOf(ValidationMetierException.class);
        assertThatThrownBy(() -> metier.consulterEtudiant(null)).isInstanceOf(ValidationMetierException.class);
        assertThatThrownBy(() -> metier.consulterEnseignant(Long.MAX_VALUE)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> metier.consulterEntreprise(Long.MAX_VALUE)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> metier.ajouterEtudiant(null, MOT_DE_PASSE)).isInstanceOf(ValidationMetierException.class);
        assertThatThrownBy(() -> metier.definirActivationCompte(adminId, false)).isInstanceOf(ConflitMetierException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"e2@example.test", "nouveau@example.test"})
    void modifierEtudiantSignaleUnMatriculeDejaUtilise(String email) {
        EtudiantVue premier = ajouterEtudiant("e1");
        EtudiantVue second = ajouterEtudiant("e2");
        assertThatThrownBy(() -> metier.modifierEtudiant(second.id(), new EtudiantDonnees(
                " " + premier.matricule() + " ", "Autre", "Prenom", email, "GL4")))
                .isInstanceOf(ConflitMetierException.class)
                .hasMessage("Ce matricule est déjà utilisé.");
        assertThat(metier.consulterEtudiant(premier.id())).isEqualTo(premier);
        assertThat(metier.consulterEtudiant(second.id())).isEqualTo(second);
    }

    @Test
    void modifierEtudiantValideLesChampsAvantLeDoublonEtAccepteSonPropreMatricule() {
        EtudiantVue premier = ajouterEtudiant("e1");
        EtudiantVue second = ajouterEtudiant("e2");
        assertThatThrownBy(() -> metier.modifierEtudiant(second.id(), new EtudiantDonnees(
                premier.matricule(), "", "Prenom", second.email(), "GL4")))
                .isInstanceOf(ValidationMetierException.class);
        EtudiantVue modifie = metier.modifierEtudiant(second.id(), new EtudiantDonnees(
                second.matricule(), "Autre", "Prenom", second.email(), "GL4"));
        assertThat(modifie.matricule()).isEqualTo(second.matricule());
        assertThat(modifie.nom()).isEqualTo("Autre");
    }

    @Test
    void modificationsSignalentUnEmailDejaUtilise() {
        EtudiantVue etudiant = ajouterEtudiant("e1");
        EnseignantVue enseignant = ajouterEnseignant("p1");
        assertThatThrownBy(() -> metier.modifierEtudiant(etudiant.id(), new EtudiantDonnees(
                "AUTRE", "Autre", "Prenom", " P1@EXAMPLE.TEST ", "GL4")))
                .isInstanceOf(ConflitMetierException.class)
                .hasMessage("Cet e-mail est déjà utilisé.");
        assertThatThrownBy(() -> metier.modifierEnseignant(enseignant.id(), new EnseignantDonnees(
                "Autre", "Prenom", etudiant.email(), "Reseaux")))
                .isInstanceOf(ConflitMetierException.class)
                .hasMessage("Cet e-mail est déjà utilisé.");
        assertThat(metier.consulterEtudiant(etudiant.id())).isEqualTo(etudiant);
        assertThat(metier.consulterEnseignant(enseignant.id())).isEqualTo(enseignant);
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "invalide"})
    void modificationsRefusentUnEmailInvalide(String email) {
        EtudiantVue etudiant = ajouterEtudiant("e1");
        EnseignantVue enseignant = ajouterEnseignant("p1");
        assertThatThrownBy(() -> metier.modifierEtudiant(etudiant.id(), new EtudiantDonnees(
                etudiant.matricule(), "Nom", "Prenom", email, "GL3")))
                .isInstanceOf(ValidationMetierException.class);
        assertThatThrownBy(() -> metier.modifierEnseignant(enseignant.id(), new EnseignantDonnees(
                "Nom", "Prenom", email, "GL"))).isInstanceOf(ValidationMetierException.class);
    }

    @Test
    void planificationAffectationEtDemarrageRespectentLeContrat() {
        EtudiantVue e = ajouterEtudiant("stage");
        EnseignantVue p = ajouterEnseignant("encadrant");
        EntrepriseVue ent = ajouterEntreprise("Entreprise");
        StageVue s = metier.creerStage(stageDonnees(e.id(), ent.id()));
        Long stageId = s.id();
        assertThat(s.etat()).isEqualTo(EtatStage.PLANIFIE);
        assertThat(s.enseignantId()).isNull();
        assertThat(s.nombreEtapes()).isEqualTo(3);
        assertThat(s.nombreEtapesValidees()).isZero();
        assertThat(metier.getEtat(s.id())).isEqualTo(EtatStage.PLANIFIE);
        assertThat(metier.consulterHistorique(s.id())).extracting(HistoriqueVue::evenement)
                .containsExactly(EvenementStage.CREATION_STAGE);
        assertThatThrownBy(() -> metier.demarrerStage(stageId)).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.creerStage(stageDonnees(e.id(), ent.id()))).isInstanceOf(ConflitMetierException.class);
        s = metier.affecterEncadrant(s.id(), p.id());
        metier.affecterEncadrant(stageId, p.id());
        assertThat(metier.consulterHistorique(stageId)).hasSize(2);
        assertThat(metier.demarrerStage(stageId).etat()).isEqualTo(EtatStage.EN_COURS);
        assertThatThrownBy(() -> metier.demarrerStage(stageId)).isInstanceOf(ConflitMetierException.class);
        connecter(e.compteId());
        assertThat(metier.listerMesStages()).extracting(StageVue::id).containsExactly(stageId);
        assertThat(metier.listerEtapes(stageId)).extracting(EtapeVue::libelle)
                .containsExactly("Analyse et cadrage", "Réalisation", "Finalisation et rapport");
        connecter(p.compteId());
        assertThat(metier.listerStagesEncadres()).extracting(StageVue::id).containsExactly(stageId);
    }

    @Test
    void transfertEtSuppressionDePlanificationSontAtomiques() {
        Scenario s = scenario(false);
        EtudiantVue autre = ajouterEtudiant("autre");
        StageVue modifie = metier.modifierStage(s.stage().id(),
                new StageDonnees(autre.id(), s.entreprise().id(), "Nouveau sujet", DEBUT, FIN));
        assertThat(modifie.etudiantId()).isEqualTo(autre.id());
        metier.creerStage(stageDonnees(s.etudiant().id(), s.entreprise().id()));
        assertThatThrownBy(() -> metier.modifierStage(s.stage().id(),
                stageDonnees(s.etudiant().id(), s.entreprise().id()))).isInstanceOf(ConflitMetierException.class);
        metier.supprimerStage(s.stage().id());
        assertThat(stages.findById(s.stage().id())).isEmpty();
        assertThat(etapes.countByStageId(s.stage().id())).isZero();
        assertThat(historiques.findByStageIdOrderByDateEvenementDescIdDesc(s.stage().id())).isEmpty();
        assertThat(etudiants.findById(autre.id())).isPresent();
        assertThat(entreprises.findById(s.entreprise().id())).isPresent();
    }

    @Test
    void participantsInactifsEtSuppressionDeReferencesSontRefuses() {
        Scenario s = scenario(false);
        assertThatThrownBy(() -> metier.definirActivationCompte(s.etudiant().compteId(), false)).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.definirActivationCompte(s.enseignant().compteId(), false)).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.supprimerEtudiant(s.etudiant().id())).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.supprimerEnseignant(s.enseignant().id())).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.supprimerEntreprise(s.entreprise().id())).isInstanceOf(ConflitMetierException.class);
        EnseignantVue inactif = ajouterEnseignant("inactif");
        metier.definirActivationCompte(inactif.compteId(), false);
        assertThatThrownBy(() -> metier.affecterEncadrant(s.stage().id(), inactif.id())).isInstanceOf(ConflitMetierException.class);
        EtudiantVue inactifEtudiant = ajouterEtudiant("inactif-etudiant");
        metier.definirActivationCompte(inactifEtudiant.compteId(), false);
        assertThatThrownBy(() -> metier.creerStage(stageDonnees(inactifEtudiant.id(), s.entreprise().id())))
                .isInstanceOf(ConflitMetierException.class);
    }

    @Test
    void datesInvalidesEtReunionExclueSontRefuseesSansTrace() {
        Scenario s = scenario(true);
        assertThatThrownBy(() -> metier.modifierStage(s.stage().id(),
                new StageDonnees(s.etudiant().id(), s.entreprise().id(), "Sujet valide", FIN, DEBUT)))
                .isInstanceOf(ValidationMetierException.class);
        connecter(s.enseignant().compteId());
        long avant = historiques.count();
        assertThatThrownBy(() -> metier.ajouterReunion(s.stage().id(), new ReunionDonnees(
                DEBUT.minusDays(1).atTime(10, 0), "Objet", null))).isInstanceOf(ValidationMetierException.class);
        assertThat(historiques.count()).isEqualTo(avant);
        metier.ajouterReunion(s.stage().id(), new ReunionDonnees(DEBUT.atTime(10, 0), "Objet", null));
        connecter(adminId);
        assertThatThrownBy(() -> metier.modifierStage(s.stage().id(), new StageDonnees(
                s.etudiant().id(), s.entreprise().id(), "Sujet modifie", DEBUT.plusDays(1), FIN)))
                .isInstanceOf(ValidationMetierException.class);
        assertThat(metier.consulterStage(s.stage().id()).dateDebut()).isEqualTo(DEBUT);
        EtudiantVue autre = ajouterEtudiant("autre");
        assertThatThrownBy(() -> metier.modifierStage(s.stage().id(), stageDonnees(autre.id(), s.entreprise().id())))
                .isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.supprimerStage(s.stage().id())).isInstanceOf(ConflitMetierException.class);
    }

    @Test
    void suiviRevisionsValidationEtClotureCouvrentLeParcoursComplet() {
        Scenario s = scenario(true);
        connecter(s.etudiant().compteId());
        List<EtapeVue> liste = metier.listerEtapes(s.stage().id());
        assertThat(metier.listerDeclarations(s.stage().id(), liste.get(0).id())).isEmpty();
        assertThat(metier.listerReunions(s.stage().id())).isEmpty();
        assertThat(metier.listerObservations(s.stage().id())).isEmpty();
        assertThat(metier.listerLivrables(s.stage().id())).isEmpty();
        assertThatThrownBy(() -> metier.declarerAvancement(s.stage().id(), liste.get(1).id(),
                new AvancementDonnees("Trop tôt"))).isInstanceOf(ConflitMetierException.class);
        DeclarationVue v1 = metier.declarerAvancement(s.stage().id(), liste.get(0).id(), new AvancementDonnees("Version initiale"));
        DeclarationVue v2 = metier.declarerAvancement(s.stage().id(), liste.get(0).id(), new AvancementDonnees("Version corrigée"));
        assertThat(metier.listerDeclarations(s.stage().id(), liste.get(0).id())).extracting(DeclarationVue::id)
                .containsExactly(v2.id(), v1.id());
        LivrableVue description = metier.deposerLivrable(s.stage().id(), new LivrableDonnees("Rapport", "Informations", null));
        LivrableVue lien = metier.deposerLivrable(s.stage().id(), new LivrableDonnees("Lien", null, "https://example.org/rapport"));
        assertThat(description.lien()).isNull();
        assertThat(lien.description()).isNull();
        assertThat(metier.listerLivrables(s.stage().id())).hasSize(2);
        connecter(s.enseignant().compteId());
        assertThatThrownBy(() -> metier.validerEtape(s.stage().id(), liste.get(0).id(), v1.id()))
                .isInstanceOf(ConflitMetierException.class);
        EtapeVue validee = metier.validerEtape(s.stage().id(), liste.get(0).id(), v2.id());
        assertThat(validee.declarationValideeId()).isEqualTo(v2.id());
        assertThat(validee.validateurId()).isEqualTo(s.enseignant().id());
        assertThat(validee.dateValidation()).isNotNull();
        assertThatThrownBy(() -> metier.validerEtape(s.stage().id(), liste.get(0).id(), v2.id()))
                .isInstanceOf(ConflitMetierException.class);
        for (int i = 1; i < 3; i++) {
            connecter(s.etudiant().compteId());
            DeclarationVue d = metier.declarerAvancement(s.stage().id(), liste.get(i).id(),
                    new AvancementDonnees("Travail de l'étape " + i));
            connecter(s.enseignant().compteId());
            metier.validerEtape(s.stage().id(), liste.get(i).id(), d.id());
        }
        assertThat(metier.getEtat(s.stage().id())).isEqualTo(EtatStage.TERMINE);
        assertThat(metier.consulterStage(s.stage().id()).nombreEtapesValidees()).isEqualTo(3);
        List<HistoriqueVue> historique = metier.consulterHistorique(s.stage().id());
        assertThat(historique.get(0).evenement()).isEqualTo(EvenementStage.CLOTURE_STAGE);
        assertThat(historique.get(1).evenement()).isEqualTo(EvenementStage.VALIDATION_ETAPE);
        assertThat(historique.get(0).ancienEtat()).isEqualTo(EtatStage.EN_COURS);
        assertThat(historique.get(0).nouvelEtat()).isEqualTo(EtatStage.TERMINE);
        assertThat(historique.get(0).roleAuteur()).isEqualTo(Role.ENSEIGNANT);
        assertThat(historique.toString()).doesNotContain(MOT_DE_PASSE, "Version corrigée", "https://example.org");
        connecter(s.etudiant().compteId());
        assertThatThrownBy(() -> metier.deposerLivrable(s.stage().id(), new LivrableDonnees("Tardif", "Texte", null)))
                .isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.declarerAvancement(s.stage().id(), liste.get(2).id(), new AvancementDonnees("Tardif")))
                .isInstanceOf(ConflitMetierException.class);
        connecter(adminId);
        assertThat(metier.consulterStatistiques()).isEqualTo(new StatistiquesStages(1, 0, 0, 1, 1, 0));
        assertThatThrownBy(() -> metier.affecterEncadrant(s.stage().id(), s.enseignant().id())).isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> metier.modifierStage(s.stage().id(), stageDonnees(s.etudiant().id(), s.entreprise().id())))
                .isInstanceOf(ConflitMetierException.class);
        metier.creerStage(stageDonnees(s.etudiant().id(), s.entreprise().id()));
        assertThat(metier.consulterStatistiques()).isEqualTo(new StatistiquesStages(2, 1, 0, 1, 1, 1));
    }

    @Test
    void reaffectationTransfereLesDroitsEtPreserveLesAuteurs() {
        Scenario s = scenario(true);
        connecter(s.enseignant().compteId());
        ReunionVue reunion = metier.ajouterReunion(s.stage().id(),
                new ReunionDonnees(DEBUT.atTime(10, 30), "Suivi", null));
        metier.ajouterObservation(s.stage().id(), new ObservationDonnees(TypeObservation.OBSERVATION, "Observation privée"));
        metier.ajouterObservation(s.stage().id(), new ObservationDonnees(TypeObservation.RECOMMANDATION, "Recommandation privée"));
        assertThat(metier.listerObservations(s.stage().id())).hasSize(2);
        connecter(adminId);
        EnseignantVue nouveau = ajouterEnseignant("nouveau");
        metier.affecterEncadrant(s.stage().id(), nouveau.id());
        metier.definirActivationCompte(s.enseignant().compteId(), false);
        metier.definirActivationCompte(s.enseignant().compteId(), true);
        assertThatThrownBy(() -> metier.supprimerEnseignant(s.enseignant().id())).isInstanceOf(ConflitMetierException.class);
        connecter(s.enseignant().compteId());
        assertThat(metier.listerStagesEncadres()).isEmpty();
        assertThatThrownBy(() -> metier.consulterStage(s.stage().id())).isInstanceOf(AccesInterditException.class);
        assertThatThrownBy(() -> metier.ajouterObservation(s.stage().id(),
                new ObservationDonnees(TypeObservation.OBSERVATION, "Interdit"))).isInstanceOf(AccesInterditException.class);
        connecter(nouveau.compteId());
        ReunionVue modifiee = metier.modifierReunion(s.stage().id(), reunion.id(),
                new ReunionDonnees(DEBUT.plusDays(1).atTime(11, 0), "Modifiée", "Compte rendu"));
        assertThat(modifiee.enseignantId()).isEqualTo(s.enseignant().id());
        assertThat(modifiee.auteur()).isEqualTo("Leila Mansour");
        assertThat(metier.listerReunions(s.stage().id())).containsExactly(modifiee);
        metier.supprimerReunion(s.stage().id(), reunion.id());
        assertThat(metier.listerReunions(s.stage().id())).isEmpty();
        connecter(s.etudiant().compteId());
        assertThat(metier.listerObservations(s.stage().id())).hasSize(2);
        assertThat(metier.consulterHistorique(s.stage().id())).extracting(HistoriqueVue::evenement)
                .contains(EvenementStage.REAFFECTATION, EvenementStage.MODIFICATION_REUNION,
                        EvenementStage.SUPPRESSION_REUNION, EvenementStage.AJOUT_OBSERVATION);
    }

    @Test
    void accesCroisesEtRessourcesImbriqueesSontControles() {
        Scenario s = scenario(true);
        EtudiantVue autre = ajouterEtudiant("second");
        StageVue autreStage = metier.creerStage(stageDonnees(autre.id(), s.entreprise().id()));
        metier.affecterEncadrant(autreStage.id(), s.enseignant().id());
        metier.demarrerStage(autreStage.id());
        connecter(autre.compteId());
        assertThatThrownBy(() -> metier.consulterStage(s.stage().id())).isInstanceOf(AccesInterditException.class);
        assertThatThrownBy(() -> metier.consulterHistorique(s.stage().id())).isInstanceOf(AccesInterditException.class);
        assertThatThrownBy(() -> metier.getEtat(s.stage().id())).isInstanceOf(AccesInterditException.class);
        Long etapeAutre = metier.listerEtapes(autreStage.id()).get(0).id();
        DeclarationVue declaration = metier.declarerAvancement(autreStage.id(), etapeAutre, new AvancementDonnees("Travail"));
        connecter(s.enseignant().compteId());
        ReunionVue reunion = metier.ajouterReunion(autreStage.id(), new ReunionDonnees(DEBUT.atTime(10, 0), "Réunion", null));
        assertThatThrownBy(() -> metier.modifierReunion(s.stage().id(), reunion.id(),
                new ReunionDonnees(DEBUT.atTime(10, 0), "Objet", null))).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> metier.supprimerReunion(s.stage().id(), reunion.id())).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> metier.listerDeclarations(s.stage().id(), etapeAutre)).isInstanceOf(RessourceIntrouvableException.class);
        Long etape = metier.listerEtapes(s.stage().id()).get(0).id();
        assertThatThrownBy(() -> metier.validerEtape(s.stage().id(), etape, declaration.id()))
                .isInstanceOf(RessourceIntrouvableException.class);
        connecter(adminId);
        assertThatThrownBy(() -> metier.listerObservations(s.stage().id())).isInstanceOf(AccesInterditException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "javascript:alert(1)", "/rapport.pdf", "ftp://example.org/test", "https://", "https://bad host"})
    void livrablesInvalidesNeCreentNiDepotNiHistorique(String lien) {
        Scenario s = scenario(true);
        connecter(s.etudiant().compteId());
        long avant = historiques.count();
        assertThatThrownBy(() -> metier.deposerLivrable(s.stage().id(), new LivrableDonnees("Titre", null, lien)))
                .isInstanceOf(ValidationMetierException.class);
        assertThat(livrables.count()).isZero();
        assertThat(historiques.count()).isEqualTo(avant);
    }

    @Test
    void suiviAvantDemarrageEstRefuse() {
        Scenario s = scenario(false);
        connecter(s.etudiant().compteId());
        Long etape = metier.listerEtapes(s.stage().id()).get(0).id();
        assertThatThrownBy(() -> metier.declarerAvancement(s.stage().id(), etape, new AvancementDonnees("Texte")))
                .isInstanceOf(ConflitMetierException.class);
        connecter(s.enseignant().compteId());
        assertThatThrownBy(() -> metier.ajouterReunion(s.stage().id(),
                new ReunionDonnees(DEBUT.atTime(10, 0), "Objet", null))).isInstanceOf(ConflitMetierException.class);
    }

    @Test
    void rollbackAnnuleStageEtapesHistoriqueEtCompteProfil() {
        EtudiantVue e = ajouterEtudiant("rollback");
        EntrepriseVue entreprise = ajouterEntreprise("Entreprise");
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            metier.creerStage(stageDonnees(e.id(), entreprise.id()));
            metier.ajouterEnseignant(new EnseignantDonnees("Nom", "Prenom", "rollback-prof@example.test", "GL"), MOT_DE_PASSE);
            throw new IllegalStateException("Annulation volontaire du test");
        })).isInstanceOf(IllegalStateException.class);
        transaction.executeWithoutResult(status -> {
            assertThat(stages.count()).isZero();
            assertThat(etapes.count()).isZero();
            assertThat(historiques.count()).isZero();
            assertThat(enseignants.count()).isZero();
            assertThat(comptes.existsByEmailIgnoreCase("rollback-prof@example.test")).isFalse();
        });
    }
}
