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
import tn.iit.gestionstages.metier.dto.EnseignantVue;
import tn.iit.gestionstages.metier.enums.Role;

/** CRUD des enseignants : formulaires, erreurs, redirections, droits et CSRF. */
class EnseignantSsrTest extends SsrTestSupport {

    private static final String LISTE = "/admin/enseignants";
    private static final String SECRET = "Secret-initial-1";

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

    private MockHttpServletRequestBuilder formulaire(String url, String nom, String email) {
        return post(url).session(admin).param("_csrf", csrf).param("nom", nom)
                .param("prenom", "Sara").param("email", email).param("specialite", "Réseaux");
    }

    private MockHttpServletRequestBuilder creation(String nom, String email) {
        return formulaire(LISTE, nom, email)
                .param("motDePasseInitial", SECRET).param("confirmationMotDePasse", SECRET);
    }

    private ResultActions formulaireReaffiche(ResultActions resultat, String mode) throws Exception {
        return resultat.andExpect(status().isOk()).andExpect(view().name("admin/enseignants/form"))
                .andExpect(model().attribute("mode", mode))
                .andExpect(content().string(not(containsString(SECRET))));
    }

    @Test
    void laListeVideEstExplicite() throws Exception {
        mvc.perform(get(LISTE).session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/enseignants/liste"))
                .andExpect(content().string(containsString("Aucun enseignant enregistré.")));
    }

    @Test
    void laListePresenteLesActionsEnPostAvecCsrf() throws Exception {
        EnseignantVue e = enseignant("un");
        mvc.perform(get(LISTE).session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Leila Mansour")))
                .andExpect(content().string(containsString("un@example.test")))
                .andExpect(content().string(containsString("Actif")))
                .andExpect(content().string(containsString("href=\"/admin/enseignants/" + e.id() + "/modifier\"")))
                .andExpect(content().string(containsString("action=\"/admin/enseignants/" + e.id() + "/supprimer\"")))
                .andExpect(content().string(not(containsString("href=\"/admin/enseignants/" + e.id() + "/supprimer"))));
    }

    @Test
    void laCreationAjouteLeProfilEtUnCompteUtilisable() throws Exception {
        mvc.perform(creation("Trabelsi", "sara@example.test")).andExpect(status().isFound())
                .andExpect(redirectedUrl(LISTE)).andExpect(flash().attribute("succes", "L'enseignant a été ajouté."));
        var compte = comptes.findByEmailIgnoreCase("sara@example.test").orElseThrow();
        assertThat(compte.getRole()).isEqualTo(Role.ENSEIGNANT);
        assertThat(encoder.matches(SECRET, compte.getMotDePasseHash())).isTrue();
        assertThat(enseignants.count()).isEqualTo(1);
    }

    @Test
    void lesChampsVidesSontSignalesSansEcriture() throws Exception {
        formulaireReaffiche(mvc.perform(post(LISTE).session(admin).param("_csrf", csrf)), "creation")
                .andExpect(model().attributeHasFieldErrors("enseignant", "nom", "prenom", "email",
                        "specialite", "motDePasseInitial"))
                .andExpect(content().string(containsString("La spécialité est obligatoire")));
        assertThat(enseignants.count()).isZero();
    }

    @Test
    void uneErreurConserveLaSaisieMaisJamaisLesMotsDePasse() throws Exception {
        formulaireReaffiche(mvc.perform(creation("Trabelsi", "pas-un-email")), "creation")
                .andExpect(model().attributeHasFieldErrors("enseignant", "email"))
                .andExpect(content().string(containsString("value=\"Trabelsi\"")))
                .andExpect(content().string(containsString("value=\"pas-un-email\"")));
        assertThat(enseignants.count()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"Secret-initial-1,different,confirmationMotDePasse", "court,court,motDePasseInitial"})
    void lesMotsDePasseIncorrectsSontRefuses(String motDePasse, String confirmation, String champ) throws Exception {
        formulaireReaffiche(mvc.perform(formulaire(LISTE, "Trabelsi", "sara@example.test")
                .param("motDePasseInitial", motDePasse).param("confirmationMotDePasse", confirmation)), "creation")
                .andExpect(model().attributeHasFieldErrors("enseignant", champ));
        assertThat(enseignants.count()).isZero();
    }

    @Test
    void unEmailDejaUtiliseReafficheLeFormulaire() throws Exception {
        enseignant("un");
        formulaireReaffiche(mvc.perform(creation("Trabelsi", "UN@example.test")), "creation")
                .andExpect(model().attribute("erreur", "Cet e-mail est déjà utilisé."))
                .andExpect(content().string(containsString("value=\"Trabelsi\"")));
        assertThat(enseignants.count()).isEqualTo(1);
    }

    @Test
    void laModificationEstPrerempliePuisEnregistree() throws Exception {
        EnseignantVue e = enseignant("un");
        String url = LISTE + "/" + e.id() + "/modifier";
        formulaireReaffiche(mvc.perform(get(url).session(admin)), "modification")
                .andExpect(model().attribute("id", e.id()))
                .andExpect(content().string(containsString("value=\"Mansour\"")))
                .andExpect(content().string(not(containsString("type=\"password\""))));
        mvc.perform(formulaire(url, "Trabelsi", "sara@example.test")).andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("succes", "L'enseignant a été modifié."));
        connecter(adminId);
        assertThat(metier.consulterEnseignant(e.id()).nom()).isEqualTo("Trabelsi");
        assertThat(metier.consulterEnseignant(e.id()).email()).isEqualTo("sara@example.test");
    }

    @Test
    void laModificationIgnoreMotDePasseEtChampsNonAutorises() throws Exception {
        EnseignantVue e = enseignant("un");
        String hash = comptes.findById(e.compteId()).orElseThrow().getMotDePasseHash();
        mvc.perform(formulaire(LISTE + "/" + e.id() + "/modifier", "Trabelsi", "un@example.test")
                        .param("motDePasseInitial", SECRET).param("confirmationMotDePasse", SECRET)
                        .param("role", "ADMIN").param("actif", "false"))
                .andExpect(redirectedUrl(LISTE));
        var compte = comptes.findById(e.compteId()).orElseThrow();
        assertThat(compte.getMotDePasseHash()).isEqualTo(hash);
        assertThat(compte.getRole()).isEqualTo(Role.ENSEIGNANT);
        assertThat(compte.isActif()).isTrue();
    }

    @Test
    void uneModificationRefuseeNEcritRien() throws Exception {
        enseignant("un");
        EnseignantVue deux = enseignant("deux");
        String url = LISTE + "/" + deux.id() + "/modifier";
        formulaireReaffiche(mvc.perform(formulaire(url, "Mansour", "un@example.test")), "modification")
                .andExpect(model().attribute("id", deux.id()))
                .andExpect(model().attributeExists("erreur"))
                .andExpect(content().string(containsString("action=\"" + url + "\"")));
        formulaireReaffiche(mvc.perform(formulaire(url, "", "deux@example.test")), "modification")
                .andExpect(model().attributeHasFieldErrors("enseignant", "nom"));
        connecter(adminId);
        assertThat(metier.consulterEnseignant(deux.id())).isEqualTo(deux);
    }

    @Test
    void laSuppressionRetireLeProfilEtLeCompte() throws Exception {
        EnseignantVue e = enseignant("un");
        mvc.perform(post(LISTE + "/" + e.id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE)).andExpect(flash().attribute("succes", "L'enseignant a été supprimé."));
        assertThat(enseignants.count()).isZero();
        assertThat(comptes.existsById(e.compteId())).isFalse();
    }

    @Test
    void unEncadrantNEstPasSupprime() throws Exception {
        Scenario s = scenario(false);
        deconnecter();
        mvc.perform(post(LISTE + "/" + s.enseignant().id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("erreur", "Cet enseignant est encore référencé."));
        assertThat(enseignants.existsById(s.enseignant().id())).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"999999,404,404", "abc,400,400", "0,400,200"})
    void lesIdentifiantsInvalidesOntLeurPageErreur(String id, int statut, int statutFormulaire) throws Exception {
        mvc.perform(get(LISTE + "/" + id + "/modifier").session(admin))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        // un identifiant nul est refuse par le metier, donc signale dans le formulaire
        mvc.perform(formulaire(LISTE + "/" + id + "/modifier", "Trabelsi", "sara@example.test"))
                .andExpect(status().is(statutFormulaire));
        mvc.perform(post(LISTE + "/" + id + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
    }

    @Test
    void lesMutationsSansCsrfSontRefusees() throws Exception {
        EnseignantVue e = enseignant("un");
        for (String url : new String[]{LISTE, LISTE + "/" + e.id() + "/modifier", LISTE + "/" + e.id() + "/supprimer"}) {
            mvc.perform(post(url).session(admin).param("nom", "Trabelsi")
                            .param("prenom", "Sara").param("email", "sara@example.test").param("specialite", "Réseaux")
                            .param("motDePasseInitial", SECRET).param("confirmationMotDePasse", SECRET))
                    .andExpect(status().isForbidden());
        }
        connecter(adminId);
        assertThat(metier.listerEnseignants()).containsExactly(e);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/nouveau"})
    void unEnseignantNAccedePasALAdministration(String suite) throws Exception {
        enseignant("un");
        mvc.perform(get(LISTE + suite).session(sessionSansDroit("un@example.test"))).andExpect(status().isForbidden());
    }
}
