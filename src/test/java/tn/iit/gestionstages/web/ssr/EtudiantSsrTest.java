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
import tn.iit.gestionstages.metier.dto.EtudiantVue;
import tn.iit.gestionstages.metier.enums.Role;

/** CRUD des etudiants : formulaires, erreurs, redirections, droits et CSRF. */
class EtudiantSsrTest extends SsrTestSupport {

    private static final String LISTE = "/admin/etudiants";
    private static final String SECRET = "Secret-initial-1";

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

    private MockHttpServletRequestBuilder formulaire(String url, String matricule, String email) {
        return post(url).session(admin).param("_csrf", csrf).param("matricule", matricule)
                .param("nom", "Trabelsi").param("prenom", "Sara").param("email", email).param("classe", "GL3");
    }

    private MockHttpServletRequestBuilder creation(String matricule, String email) {
        return formulaire(LISTE, matricule, email)
                .param("motDePasseInitial", SECRET).param("confirmationMotDePasse", SECRET);
    }

    private ResultActions formulaireReaffiche(ResultActions resultat, String mode) throws Exception {
        return resultat.andExpect(status().isOk()).andExpect(view().name("admin/etudiants/form"))
                .andExpect(model().attribute("mode", mode))
                .andExpect(content().string(not(containsString(SECRET))));
    }

    @Test
    void laListeVideEstExplicite() throws Exception {
        mvc.perform(get(LISTE).session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/etudiants/liste"))
                .andExpect(content().string(containsString("Aucun étudiant enregistré.")));
    }

    @Test
    void laListePresenteLesActionsEnPostAvecCsrf() throws Exception {
        EtudiantVue e = etudiant("un");
        mvc.perform(get(LISTE).session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Amine Ben Ali")))
                .andExpect(content().string(containsString("un@example.test")))
                .andExpect(content().string(containsString("Actif")))
                .andExpect(content().string(containsString("href=\"/admin/etudiants/" + e.id() + "/modifier\"")))
                .andExpect(content().string(containsString("action=\"/admin/etudiants/" + e.id() + "/supprimer\"")))
                .andExpect(content().string(not(containsString("href=\"/admin/etudiants/" + e.id() + "/supprimer"))));
    }

    @Test
    void laCreationAjouteLeProfilEtUnCompteUtilisable() throws Exception {
        mvc.perform(creation("IIT-9", "sara@example.test")).andExpect(status().isFound())
                .andExpect(redirectedUrl(LISTE)).andExpect(flash().attribute("succes", "L'étudiant a été ajouté."));
        var compte = comptes.findByEmailIgnoreCase("sara@example.test").orElseThrow();
        assertThat(compte.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(encoder.matches(SECRET, compte.getMotDePasseHash())).isTrue();
        assertThat(etudiants.existsByMatricule("IIT-9")).isTrue();
    }

    @Test
    void lesChampsVidesSontSignalesSansEcriture() throws Exception {
        formulaireReaffiche(mvc.perform(post(LISTE).session(admin).param("_csrf", csrf)), "creation")
                .andExpect(model().attributeHasFieldErrors("etudiant", "matricule", "nom", "prenom", "email",
                        "classe", "motDePasseInitial"))
                .andExpect(content().string(containsString("Le matricule est obligatoire")));
        assertThat(etudiants.count()).isZero();
    }

    @Test
    void uneErreurConserveLaSaisieMaisJamaisLesMotsDePasse() throws Exception {
        formulaireReaffiche(mvc.perform(creation("IIT-9", "pas-un-email")), "creation")
                .andExpect(model().attributeHasFieldErrors("etudiant", "email"))
                .andExpect(content().string(containsString("value=\"IIT-9\"")))
                .andExpect(content().string(containsString("value=\"pas-un-email\"")));
        assertThat(etudiants.count()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"Secret-initial-1,different,confirmationMotDePasse", "court,court,motDePasseInitial"})
    void lesMotsDePasseIncorrectsSontRefuses(String motDePasse, String confirmation, String champ) throws Exception {
        formulaireReaffiche(mvc.perform(formulaire(LISTE, "IIT-9", "sara@example.test")
                .param("motDePasseInitial", motDePasse).param("confirmationMotDePasse", confirmation)), "creation")
                .andExpect(model().attributeHasFieldErrors("etudiant", champ));
        assertThat(etudiants.count()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"IIT-un,autre@example.test,Ce matricule est déjà utilisé.",
            "IIT-9,UN@example.test,Cet e-mail est déjà utilisé."})
    void lesDoublonsReaffichentLeFormulaire(String matricule, String email, String message) throws Exception {
        etudiant("un");
        formulaireReaffiche(mvc.perform(creation(matricule, email)), "creation")
                .andExpect(model().attribute("erreur", message))
                .andExpect(content().string(containsString("value=\"" + matricule + "\"")))
                .andExpect(content().string(containsString(message)));
        assertThat(etudiants.count()).isEqualTo(1);
    }

    @Test
    void laModificationEstPrerempliePuisEnregistree() throws Exception {
        EtudiantVue e = etudiant("un");
        String url = LISTE + "/" + e.id() + "/modifier";
        formulaireReaffiche(mvc.perform(get(url).session(admin)), "modification")
                .andExpect(model().attribute("id", e.id()))
                .andExpect(content().string(containsString("value=\"IIT-un\"")))
                .andExpect(content().string(not(containsString("type=\"password\""))));
        mvc.perform(formulaire(url, "IIT-un", "sara@example.test")).andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("succes", "L'étudiant a été modifié."));
        connecter(adminId);
        assertThat(metier.consulterEtudiant(e.id()).nom()).isEqualTo("Trabelsi");
        assertThat(metier.consulterEtudiant(e.id()).email()).isEqualTo("sara@example.test");
    }

    @Test
    void laModificationIgnoreMotDePasseEtChampsNonAutorises() throws Exception {
        EtudiantVue e = etudiant("un");
        String hash = comptes.findById(e.compteId()).orElseThrow().getMotDePasseHash();
        mvc.perform(formulaire(LISTE + "/" + e.id() + "/modifier", "IIT-un", "un@example.test")
                        .param("motDePasseInitial", SECRET).param("confirmationMotDePasse", SECRET)
                        .param("role", "ADMIN").param("actif", "false"))
                .andExpect(redirectedUrl(LISTE));
        var compte = comptes.findById(e.compteId()).orElseThrow();
        assertThat(compte.getMotDePasseHash()).isEqualTo(hash);
        assertThat(compte.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(compte.isActif()).isTrue();
    }

    @Test
    void uneModificationRefuseeNEcritRien() throws Exception {
        etudiant("un");
        EtudiantVue deux = etudiant("deux");
        String url = LISTE + "/" + deux.id() + "/modifier";
        formulaireReaffiche(mvc.perform(formulaire(url, "IIT-un", "deux@example.test")), "modification")
                .andExpect(model().attribute("id", deux.id()))
                .andExpect(model().attributeExists("erreur"))
                .andExpect(content().string(containsString("action=\"" + url + "\"")));
        formulaireReaffiche(mvc.perform(formulaire(url, "", "deux@example.test")), "modification")
                .andExpect(model().attributeHasFieldErrors("etudiant", "matricule"));
        connecter(adminId);
        assertThat(metier.consulterEtudiant(deux.id())).isEqualTo(deux);
    }

    @Test
    void laSuppressionRetireLeProfilEtLeCompte() throws Exception {
        EtudiantVue e = etudiant("un");
        mvc.perform(post(LISTE + "/" + e.id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE)).andExpect(flash().attribute("succes", "L'étudiant a été supprimé."));
        assertThat(etudiants.count()).isZero();
        assertThat(comptes.existsById(e.compteId())).isFalse();
    }

    @Test
    void unEtudiantAvecUnStageNEstPasSupprime() throws Exception {
        Scenario s = scenario(false);
        deconnecter();
        mvc.perform(post(LISTE + "/" + s.etudiant().id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("erreur", "Cet étudiant est encore référencé."));
        assertThat(etudiants.existsById(s.etudiant().id())).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"999999,404,404", "abc,400,400", "0,400,200"})
    void lesIdentifiantsInvalidesOntLeurPageErreur(String id, int statut, int statutFormulaire) throws Exception {
        mvc.perform(get(LISTE + "/" + id + "/modifier").session(admin))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        // un identifiant nul est refuse par le metier, donc signale dans le formulaire
        mvc.perform(formulaire(LISTE + "/" + id + "/modifier", "IIT-9", "sara@example.test"))
                .andExpect(status().is(statutFormulaire));
        mvc.perform(post(LISTE + "/" + id + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
    }

    @Test
    void lesMutationsSansCsrfSontRefusees() throws Exception {
        EtudiantVue e = etudiant("un");
        for (String url : new String[]{LISTE, LISTE + "/" + e.id() + "/modifier", LISTE + "/" + e.id() + "/supprimer"}) {
            mvc.perform(post(url).session(admin).param("matricule", "IIT-9").param("nom", "Trabelsi")
                            .param("prenom", "Sara").param("email", "sara@example.test").param("classe", "GL3")
                            .param("motDePasseInitial", SECRET).param("confirmationMotDePasse", SECRET))
                    .andExpect(status().isForbidden());
        }
        connecter(adminId);
        assertThat(metier.listerEtudiants()).containsExactly(e);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/nouveau"})
    void unEtudiantNAccedePasALAdministration(String suite) throws Exception {
        etudiant("un");
        mvc.perform(get(LISTE + suite).session(sessionSansDroit("un@example.test"))).andExpect(status().isForbidden());
    }
}
