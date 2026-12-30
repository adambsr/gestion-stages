package tn.iit.gestionstages.web.ssr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.iit.gestionstages.metier.dto.AvancementDonnees;
import tn.iit.gestionstages.metier.dto.EntrepriseVue;
import tn.iit.gestionstages.metier.dto.EtapeVue;
import tn.iit.gestionstages.metier.dto.EtudiantVue;
import tn.iit.gestionstages.metier.dto.StageVue;
import tn.iit.gestionstages.metier.enums.EtatStage;

/** Creation, detail, modification et suppression des stages. */
class StageSsrTest extends SsrTestSupport {

    private static final String LISTE = "/admin/stages";

    private MockHttpSession admin;
    private String csrf;

    @BeforeEach
    void connecterAdministrateur() throws Exception {
        admin = login("admin@example.test");
        csrf = jeton(mvc.perform(get(LISTE + "/nouveau").session(admin)).andReturn());
    }

    private EtudiantVue etudiant(String suffixe) {
        connecter(adminId);
        EtudiantVue etudiant = ajouterEtudiant(suffixe);
        deconnecter();
        return etudiant;
    }

    private EntrepriseVue entreprise() {
        connecter(adminId);
        EntrepriseVue entreprise = ajouterEntreprise("Atlas");
        deconnecter();
        return entreprise;
    }

    private Scenario stage(boolean enCours) {
        Scenario s = scenario(enCours);
        deconnecter();
        return s;
    }

    /** Les trois etapes declarees puis validees terminent le stage. */
    private Scenario stageTermine() {
        Scenario s = scenario(true);
        Long id = s.stage().id();
        connecter(s.etudiant().compteId());
        for (EtapeVue etape : metier.listerEtapes(id)) {
            connecter(s.etudiant().compteId());
            Long declaration = metier.declarerAvancement(id, etape.id(), new AvancementDonnees("Fait")).id();
            connecter(s.enseignant().compteId());
            metier.validerEtape(id, etape.id(), declaration);
        }
        deconnecter();
        return s;
    }

    private StageVue relire(Long id) {
        connecter(adminId);
        StageVue stage = metier.consulterStage(id);
        deconnecter();
        return stage;
    }

    private MockHttpServletRequestBuilder formulaire(String url, Object etudiantId, Object entrepriseId, String sujet,
            String debut, String fin) {
        return post(url).session(admin).param("_csrf", csrf).param("etudiantId", String.valueOf(etudiantId))
                .param("entrepriseId", String.valueOf(entrepriseId)).param("sujet", sujet)
                .param("dateDebut", debut).param("dateFin", fin);
    }

    private ResultActions formulaireReaffiche(ResultActions resultat, String mode) throws Exception {
        return resultat.andExpect(status().isOk()).andExpect(view().name("admin/stages/form"))
                .andExpect(model().attribute("mode", mode))
                .andExpect(model().attributeExists("stage", "etudiants", "entreprises"));
    }

    @Test
    void leFormulaireProposeLesEtudiantsActifsEtLesEntreprises() throws Exception {
        etudiant("actif");
        EtudiantVue inactif = etudiant("inactif");
        connecter(adminId);
        metier.definirActivationCompte(inactif.compteId(), false);
        EntrepriseVue e = entreprise();
        formulaireReaffiche(mvc.perform(get(LISTE + "/nouveau").session(admin)), "creation")
                .andExpect(content().string(containsString("Amine Ben Ali (IIT-actif)")))
                .andExpect(content().string(not(containsString("IIT-inactif"))))
                .andExpect(content().string(containsString("<option value=\"" + e.id() + "\">Atlas</option>")));
    }

    @Test
    void laCreationRedirigeVersLeDetail() throws Exception {
        EtudiantVue e = etudiant("un");
        Long entrepriseId = entreprise().id();
        // l'etat et l'encadrant envoyes en plus sont ignores
        mvc.perform(formulaire(LISTE, e.id(), entrepriseId, "Portail web", "2027-02-01", "2027-05-31")
                        .param("etat", "TERMINE").param("enseignantId", "1"))
                .andExpect(status().isFound()).andExpect(flash().attribute("succes", "Le stage a été ajouté."))
                .andExpect(redirectedUrlPattern(LISTE + "/{id:\\d+}"));
        StageVue cree = relire(stages.findAll().get(0).getId());
        assertThat(cree.sujet()).isEqualTo("Portail web");
        assertThat(cree.dateDebut()).isEqualTo(DEBUT);
        assertThat(cree.dateFin()).isEqualTo(FIN);
        assertThat(cree.etat()).isEqualTo(EtatStage.PLANIFIE);
        assertThat(cree.enseignantId()).isNull();
    }

    @Test
    void lesChampsVidesSontSignalesSansEcriture() throws Exception {
        formulaireReaffiche(mvc.perform(post(LISTE).session(admin).param("_csrf", csrf)), "creation")
                .andExpect(model().attributeHasFieldErrors("stage",
                        "etudiantId", "entrepriseId", "sujet", "dateDebut", "dateFin"));
        assertThat(stages.count()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"ab,2027-02-01,2027-05-31,sujet,Le sujet doit contenir entre 3 et 200 caractères",
            "Portail web,01/02/2027,2027-05-31,dateDebut,La date n&#39;est pas valide",
            "Portail web,2027-05-31,2027-02-01,dateFin,La période du stage est invalide."})
    void uneSaisieInvalideConserveLesChoix(String sujet, String debut, String fin, String champ, String message)
            throws Exception {
        EtudiantVue e = etudiant("un");
        Long entrepriseId = entreprise().id();
        formulaireReaffiche(mvc.perform(formulaire(LISTE, e.id(), entrepriseId, sujet, debut, fin)), "creation")
                .andExpect(model().attributeHasFieldErrors("stage", champ))
                .andExpect(content().string(containsString(message)))
                .andExpect(content().string(containsString("value=\"" + sujet + "\"")))
                .andExpect(content().string(containsString("<option value=\"" + e.id() + "\" selected=\"selected\"")));
        assertThat(stages.count()).isZero();
    }

    @Test
    void unEtudiantDejaEnStageEstRefuse() throws Exception {
        Scenario s = stage(false);
        formulaireReaffiche(mvc.perform(formulaire(LISTE, s.etudiant().id(), s.entreprise().id(), "Portail web",
                "2027-02-01", "2027-05-31")), "creation")
                .andExpect(model().attribute("erreur", "Cet étudiant possède déjà un stage non terminé."));
        assertThat(stages.count()).isEqualTo(1);
    }

    @Test
    void leDetailAfficheLeStageEtSonHistorique() throws Exception {
        Scenario s = stage(false);
        String url = LISTE + "/" + s.stage().id();
        mvc.perform(get(LISTE).session(admin))
                .andExpect(content().string(containsString("href=\"" + url + "\"")));
        mvc.perform(get(url).session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/stages/detail"))
                .andExpect(model().attribute("etat", EtatStage.PLANIFIE))
                .andExpect(model().attributeExists("stage", "historique"))
                .andExpect(content().string(containsString("Application de suivi")))
                .andExpect(content().string(containsString("Leila Mansour")))
                .andExpect(content().string(containsString("Du 01/02/2027 au 31/05/2027")))
                .andExpect(content().string(containsString("Création du stage")))
                .andExpect(content().string(containsString("Affectation de l&#39;encadrant")))
                .andExpect(content().string(containsString("href=\"" + url + "/modifier\"")))
                .andExpect(content().string(containsString("action=\"" + url + "/supprimer\"")));
    }

    @Test
    void laModificationEstPrerempliePuisEnregistree() throws Exception {
        Scenario s = stage(false);
        EtudiantVue autre = etudiant("autre");
        String detail = LISTE + "/" + s.stage().id();
        formulaireReaffiche(mvc.perform(get(detail + "/modifier").session(admin)), "modification")
                .andExpect(model().attribute("id", s.stage().id()))
                .andExpect(content().string(containsString("value=\"Application de suivi\"")))
                .andExpect(content().string(containsString("value=\"2027-02-01\"")))
                .andExpect(content().string(containsString(
                        "<option value=\"" + s.etudiant().id() + "\" selected=\"selected\"")));
        mvc.perform(formulaire(detail + "/modifier", autre.id(), s.entreprise().id(), "Portail web",
                        "2027-03-01", "2027-06-30"))
                .andExpect(redirectedUrl(detail)).andExpect(flash().attribute("succes", "Le stage a été modifié."));
        StageVue modifie = relire(s.stage().id());
        assertThat(modifie.sujet()).isEqualTo("Portail web");
        assertThat(modifie.etudiantId()).isEqualTo(autre.id());
        assertThat(modifie.dateFin()).isEqualTo("2027-06-30");
    }

    @Test
    void unStageEnCoursGardeSonEtudiant() throws Exception {
        Scenario s = stage(true);
        EtudiantVue autre = etudiant("autre");
        String url = LISTE + "/" + s.stage().id() + "/modifier";
        String champCache = "type=\"hidden\" name=\"etudiantId\" value=\"" + s.etudiant().id() + "\"";
        formulaireReaffiche(mvc.perform(get(url).session(admin)), "modification")
                .andExpect(content().string(containsString(champCache)))
                .andExpect(content().string(not(containsString("id=\"etudiantId\""))));
        formulaireReaffiche(mvc.perform(formulaire(url, autre.id(), s.entreprise().id(), "Portail web",
                "2027-02-01", "2027-05-31")), "modification")
                .andExpect(model().attribute("erreur", "L'étudiant ne peut plus être remplacé."))
                .andExpect(content().string(containsString(champCache)));
        assertThat(relire(s.stage().id())).isEqualTo(s.stage());
        mvc.perform(formulaire(url, s.etudiant().id(), s.entreprise().id(), "Portail web", "2027-02-01", "2027-05-31"))
                .andExpect(redirectedUrl(LISTE + "/" + s.stage().id()));
        assertThat(relire(s.stage().id()).sujet()).isEqualTo("Portail web");
    }

    @Test
    void unStageTermineEstEnLectureSeule() throws Exception {
        Scenario s = stageTermine();
        String detail = LISTE + "/" + s.stage().id();
        mvc.perform(get(detail).session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Clôture du stage")))
                .andExpect(content().string(containsString("3 / 3")))
                .andExpect(content().string(not(containsString(detail + "/modifier"))))
                .andExpect(content().string(not(containsString(detail + "/supprimer"))));
        mvc.perform(get(detail + "/modifier").session(admin)).andExpect(redirectedUrl(detail))
                .andExpect(flash().attribute("erreur", "Le stage terminé est en lecture seule."));
        mvc.perform(formulaire(detail + "/modifier", s.etudiant().id(), s.entreprise().id(), "Portail web",
                        "2027-02-01", "2027-05-31"))
                .andExpect(model().attribute("erreur", "Le stage terminé est en lecture seule."));
        assertThat(relire(s.stage().id()).sujet()).isEqualTo("Application de suivi");
    }

    @Test
    void unePlanificationEstSupprimee() throws Exception {
        Scenario s = stage(false);
        mvc.perform(post(LISTE + "/" + s.stage().id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE)).andExpect(flash().attribute("succes", "Le stage a été supprimé."));
        assertThat(stages.count()).isZero();
        assertThat(etudiants.existsById(s.etudiant().id())).isTrue();
    }

    @Test
    void unStageDemarreNEstPasSupprime() throws Exception {
        Scenario s = stage(true);
        String detail = LISTE + "/" + s.stage().id();
        mvc.perform(get(detail).session(admin))
                .andExpect(content().string(containsString(detail + "/modifier")))
                .andExpect(content().string(not(containsString(detail + "/supprimer"))));
        mvc.perform(post(detail + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(detail))
                .andExpect(flash().attribute("erreur", "Seule une planification peut être supprimée."));
        assertThat(stages.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"999999,404", "abc,400", "0,400"})
    void lesIdentifiantsInvalidesOntLeurPageErreur(String id, int statut) throws Exception {
        for (String suite : new String[]{"", "/modifier"}) {
            mvc.perform(get(LISTE + "/" + id + suite).session(admin))
                    .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        }
        for (String suite : new String[]{"/modifier", "/supprimer"}) {
            mvc.perform(formulaire(LISTE + "/" + id + suite, 1, 1, "Portail web", "2027-02-01", "2027-05-31"))
                    .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        }
    }

    @Test
    void lesMutationsSansCsrfSontRefusees() throws Exception {
        Scenario s = stage(false);
        String detail = LISTE + "/" + s.stage().id();
        for (String url : new String[]{LISTE, detail + "/modifier", detail + "/supprimer"}) {
            mvc.perform(post(url).session(admin).param("sujet", "Autre")).andExpect(status().isForbidden());
        }
        assertThat(relire(s.stage().id())).isEqualTo(s.stage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/nouveau", "/{id}", "/{id}/modifier"})
    void lEncadrantNAccedePasALAdministration(String suite) throws Exception {
        Scenario s = stage(true);
        mvc.perform(get(LISTE + suite.replace("{id}", s.stage().id().toString()))
                .session(sessionSansDroit("enseignant@example.test"))).andExpect(status().isForbidden());
    }
}
