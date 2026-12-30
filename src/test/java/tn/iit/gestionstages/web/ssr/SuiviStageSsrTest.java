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
import tn.iit.gestionstages.metier.dto.EnseignantVue;
import tn.iit.gestionstages.metier.dto.EtapeVue;
import tn.iit.gestionstages.metier.dto.StageVue;
import tn.iit.gestionstages.metier.enums.EtatStage;

/** Affectation, demarrage, etat, historique et statistiques. */
class SuiviStageSsrTest extends SsrTestSupport {

    private static final String LISTE = "/admin/stages";

    private MockHttpSession admin;
    private String csrf;

    @BeforeEach
    void connecterAdministrateur() throws Exception {
        admin = login("admin@example.test");
        csrf = jeton(mvc.perform(get(LISTE + "/nouveau").session(admin)).andReturn());
    }

    private EnseignantVue enseignant(String suffixe) {
        connecter(adminId);
        EnseignantVue enseignant = ajouterEnseignant(suffixe);
        deconnecter();
        return enseignant;
    }

    private Long stageSansEncadrant() {
        connecter(adminId);
        Long id = metier.creerStage(stageDonnees(ajouterEtudiant("un").id(), ajouterEntreprise("Atlas").id())).id();
        deconnecter();
        return id;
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

    private MockHttpServletRequestBuilder envoyer(String url) {
        return post(url).session(admin).param("_csrf", csrf);
    }

    private ResultActions formulaireReaffiche(ResultActions resultat) throws Exception {
        return resultat.andExpect(status().isOk()).andExpect(view().name("admin/stages/affectation"))
                .andExpect(model().attributeExists("stage", "enseignants", "affectation"));
    }

    private void verifierIndicateurs(long total, long planifies, long enCours, long termines, long affectes,
            long sansEncadrant) throws Exception {
        mvc.perform(get("/admin/statistiques").session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/statistiques"))
                .andExpect(content().string(containsString("id=\"total\">" + total + "<")))
                .andExpect(content().string(containsString("id=\"planifies\">" + planifies + "<")))
                .andExpect(content().string(containsString("id=\"enCours\">" + enCours + "<")))
                .andExpect(content().string(containsString("id=\"termines\">" + termines + "<")))
                .andExpect(content().string(containsString("id=\"affectes\">" + affectes + "<")))
                .andExpect(content().string(containsString("id=\"sansEncadrant\">" + sansEncadrant + "<")));
    }

    @Test
    void lePremierEncadrantEstChoisiParmiLesEnseignantsActifs() throws Exception {
        Long id = stageSansEncadrant();
        EnseignantVue actif = enseignant("actif");
        EnseignantVue inactif = enseignant("inactif");
        connecter(adminId);
        metier.definirActivationCompte(inactif.compteId(), false);
        deconnecter();
        String detail = LISTE + "/" + id;
        mvc.perform(get(detail).session(admin))
                .andExpect(content().string(containsString("Affecter un encadrant")))
                .andExpect(content().string(not(containsString(detail + "/demarrer"))));
        formulaireReaffiche(mvc.perform(get(detail + "/affectation").session(admin)))
                .andExpect(content().string(containsString("<option value=\"" + actif.id() + "\"")))
                .andExpect(content().string(not(containsString("<option value=\"" + inactif.id() + "\""))));
        mvc.perform(envoyer(detail + "/affectation").param("enseignantId", actif.id().toString()))
                .andExpect(redirectedUrl(detail)).andExpect(flash().attribute("succes", "L'encadrant a été affecté."));
        assertThat(relire(id).enseignantId()).isEqualTo(actif.id());
        assertThat(relire(id).etat()).isEqualTo(EtatStage.PLANIFIE);
    }

    @Test
    void laReaffectationEstPossiblePendantLeStage() throws Exception {
        Scenario s = stage(true);
        EnseignantVue autre = enseignant("autre");
        String detail = LISTE + "/" + s.stage().id();
        formulaireReaffiche(mvc.perform(get(detail + "/affectation").session(admin)))
                .andExpect(content().string(containsString(
                        "<option value=\"" + s.enseignant().id() + "\" selected=\"selected\"")));
        mvc.perform(envoyer(detail + "/affectation").param("enseignantId", autre.id().toString()))
                .andExpect(redirectedUrl(detail));
        assertThat(relire(s.stage().id()).enseignantId()).isEqualTo(autre.id());
        mvc.perform(get(detail + "/historique").session(admin))
                .andExpect(content().string(containsString("Changement d&#39;encadrant")));
    }

    @Test
    void uneAffectationRefuseeReafficheLeChoix() throws Exception {
        Long id = stageSansEncadrant();
        EnseignantVue inactif = enseignant("inactif");
        connecter(adminId);
        metier.definirActivationCompte(inactif.compteId(), false);
        deconnecter();
        String url = LISTE + "/" + id + "/affectation";
        for (String valeur : new String[]{"", "abc", "0"}) {
            formulaireReaffiche(mvc.perform(envoyer(url).param("enseignantId", valeur)))
                    .andExpect(model().attributeHasErrors("affectation"));
        }
        formulaireReaffiche(mvc.perform(envoyer(url).param("enseignantId", inactif.id().toString())))
                .andExpect(model().attribute("erreur", "Le compte du participant est inactif ou incohérent."));
        assertThat(relire(id).enseignantId()).isNull();
    }

    @Test
    void leDemarrageExigeUnEncadrantEtNEstPossibleQuUneFois() throws Exception {
        Long id = stageSansEncadrant();
        String detail = LISTE + "/" + id;
        mvc.perform(envoyer(detail + "/demarrer")).andExpect(redirectedUrl(detail))
                .andExpect(flash().attribute("erreur", "Un encadrant doit être affecté."));
        assertThat(relire(id).etat()).isEqualTo(EtatStage.PLANIFIE);
        mvc.perform(envoyer(detail + "/affectation").param("enseignantId", enseignant("prof").id().toString()))
                .andExpect(redirectedUrl(detail));
        mvc.perform(get(detail).session(admin))
                .andExpect(content().string(containsString("action=\"" + detail + "/demarrer\"")));
        mvc.perform(envoyer(detail + "/demarrer")).andExpect(redirectedUrl(detail))
                .andExpect(flash().attribute("succes", "Le stage a démarré."));
        assertThat(relire(id).etat()).isEqualTo(EtatStage.EN_COURS);
        mvc.perform(get(detail).session(admin))
                .andExpect(content().string(not(containsString(detail + "/demarrer"))));
        mvc.perform(envoyer(detail + "/demarrer"))
                .andExpect(flash().attribute("erreur", "Le stage n'est pas en planification."));
    }

    @Test
    void unStageTermineNeChangePlusDEncadrant() throws Exception {
        Scenario s = stageTermine();
        String detail = LISTE + "/" + s.stage().id();
        mvc.perform(get(detail).session(admin))
                .andExpect(content().string(not(containsString(detail + "/affectation"))));
        mvc.perform(get(detail + "/affectation").session(admin)).andExpect(redirectedUrl(detail))
                .andExpect(flash().attribute("erreur", "Le stage terminé est en lecture seule."));
        formulaireReaffiche(mvc.perform(envoyer(detail + "/affectation")
                .param("enseignantId", enseignant("autre").id().toString())))
                .andExpect(model().attribute("erreur", "Le stage terminé est en lecture seule."));
        assertThat(relire(s.stage().id()).enseignantId()).isEqualTo(s.enseignant().id());
    }

    @Test
    void lEtatVientDuMetier() throws Exception {
        Scenario s = stage(true);
        mvc.perform(get(LISTE + "/" + s.stage().id() + "/etat").session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/stages/etat"))
                .andExpect(model().attribute("stageId", s.stage().id()))
                .andExpect(model().attribute("etat", EtatStage.EN_COURS))
                .andExpect(content().string(containsString(">EN_COURS<")));
    }

    @Test
    void lHistoriqueDetailleLesChangementsDEtat() throws Exception {
        Scenario s = stage(true);
        mvc.perform(get(LISTE + "/" + s.stage().id() + "/historique").session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/stages/historique"))
                .andExpect(model().attributeExists("stage", "historique"))
                .andExpect(content().string(containsString("Encadrant absent remplacé par " + s.enseignant().id())))
                .andExpect(content().string(containsString("etat-PLANIFIE")))
                .andExpect(content().string(containsString("etat-EN_COURS")));
    }

    @Test
    void lesSixIndicateursSontAffichesYComprisLesZeros() throws Exception {
        verifierIndicateurs(0, 0, 0, 0, 0, 0);
        stage(true);
        stageSansEncadrant();
        verifierIndicateurs(2, 1, 1, 0, 1, 1);
    }

    @Test
    void unStageTermineEstCompte() throws Exception {
        stageTermine();
        verifierIndicateurs(1, 0, 0, 1, 1, 0);
    }

    @ParameterizedTest
    @CsvSource({"999999,404", "abc,400", "0,400"})
    void lesIdentifiantsInvalidesOntLeurPageErreur(String id, int statut) throws Exception {
        for (String suite : new String[]{"/affectation", "/etat", "/historique"}) {
            mvc.perform(get(LISTE + "/" + id + suite).session(admin))
                    .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        }
        for (String suite : new String[]{"/affectation", "/demarrer"}) {
            mvc.perform(envoyer(LISTE + "/" + id + suite).param("enseignantId", "1"))
                    .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        }
    }

    @Test
    void lesMutationsSansCsrfSontRefusees() throws Exception {
        Scenario s = stage(false);
        EnseignantVue autre = enseignant("autre");
        for (String suite : new String[]{"/affectation", "/demarrer"}) {
            mvc.perform(post(LISTE + "/" + s.stage().id() + suite).session(admin)
                    .param("enseignantId", autre.id().toString())).andExpect(status().isForbidden());
        }
        assertThat(relire(s.stage().id())).isEqualTo(s.stage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin/stages/{id}/affectation", "/admin/stages/{id}/etat",
            "/admin/stages/{id}/historique", "/admin/statistiques"})
    void lEncadrantNAccedePasALAdministration(String url) throws Exception {
        Scenario s = stage(true);
        mvc.perform(get(url.replace("{id}", s.stage().id().toString()))
                .session(sessionSansDroit("enseignant@example.test"))).andExpect(status().isForbidden());
    }
}
