package tn.iit.gestionstages.web.ssr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.iit.gestionstages.metier.dto.EnseignantVue;
import tn.iit.gestionstages.metier.dto.EtudiantVue;

/** Activation des comptes : effet, page de retour, refus metier et parametres invalides. */
class CompteSsrTest extends SsrTestSupport {

    private MockHttpSession admin;
    private String csrf;
    private EtudiantVue etudiant;

    @BeforeEach
    void preparerCompte() throws Exception {
        connecter(adminId);
        etudiant = ajouterEtudiant("un");
        admin = login("admin@example.test");
        csrf = jeton(mvc.perform(get("/admin/etudiants").session(admin)).andReturn());
    }

    private MockHttpServletRequestBuilder activation(Object compteId, String suite) {
        return post("/admin/comptes/" + compteId + "/activation" + suite).session(admin).param("_csrf", csrf);
    }

    private boolean actif(Long compteId) {
        return comptes.findById(compteId).orElseThrow().isActif();
    }

    @Test
    void leCompteEstDesactivePuisReactiveDepuisLaListe() throws Exception {
        String action = "action=\"/admin/comptes/" + etudiant.compteId() + "/activation?origine=etudiants\"";
        mvc.perform(get("/admin/etudiants").session(admin))
                .andExpect(content().string(containsString(action)))
                .andExpect(content().string(containsString("name=\"actif\" value=\"false\"")));
        mvc.perform(activation(etudiant.compteId(), "?origine=etudiants").param("actif", "false"))
                .andExpect(status().isFound()).andExpect(redirectedUrl("/admin/etudiants"))
                .andExpect(flash().attribute("succes", "Le compte a été désactivé."));
        assertThat(actif(etudiant.compteId())).isFalse();
        mvc.perform(get("/admin/etudiants").session(admin))
                .andExpect(content().string(containsString("Inactif")))
                .andExpect(content().string(containsString("name=\"actif\" value=\"true\"")));
        mvc.perform(activation(etudiant.compteId(), "?origine=etudiants").param("actif", "true"))
                .andExpect(flash().attribute("succes", "Le compte a été activé."));
        assertThat(actif(etudiant.compteId())).isTrue();
    }

    @Test
    void unCompteDesactivePerdSonAcces() throws Exception {
        MockHttpSession session = sessionSansDroit("un@example.test");
        mvc.perform(activation(etudiant.compteId(), "").param("actif", "false"))
                .andExpect(redirectedUrl("/admin"));
        deconnecter();
        mvc.perform(get("/").session(session)).andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    void laListeDesEnseignantsUtiliseLIdentifiantDuCompte() throws Exception {
        connecter(adminId);
        EnseignantVue e = ajouterEnseignant("prof");
        deconnecter();
        mvc.perform(get("/admin/enseignants").session(admin)).andExpect(content().string(containsString(
                "action=\"/admin/comptes/" + e.compteId() + "/activation?origine=enseignants\"")));
        mvc.perform(activation(e.compteId(), "?origine=enseignants").param("actif", "false"))
                .andExpect(redirectedUrl("/admin/enseignants"));
        assertThat(actif(e.compteId())).isFalse();
    }

    @Test
    void unParticipantDUnStageNonTermineResteActif() throws Exception {
        Scenario s = scenario(true);
        deconnecter();
        mvc.perform(activation(s.etudiant().compteId(), "?origine=etudiants").param("actif", "false"))
                .andExpect(redirectedUrl("/admin/etudiants"))
                .andExpect(flash().attribute("erreur", "Un stage non terminé utilise cet étudiant."));
        mvc.perform(activation(s.enseignant().compteId(), "?origine=enseignants").param("actif", "false"))
                .andExpect(redirectedUrl("/admin/enseignants"))
                .andExpect(flash().attribute("erreur", "Un stage non terminé utilise cet enseignant."));
        assertThat(actif(s.etudiant().compteId())).isTrue();
        assertThat(actif(s.enseignant().compteId())).isTrue();
    }

    @Test
    void leCompteAdministrateurNEstPasModifiable() throws Exception {
        mvc.perform(activation(adminId, "").param("actif", "false"))
                .andExpect(redirectedUrl("/admin")).andExpect(flash().attributeExists("erreur"));
        assertThat(actif(adminId)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"entreprises", "", "https://exemple.test"})
    void uneOrigineInconnueEstRefuseeAvantEcriture(String origine) throws Exception {
        mvc.perform(activation(etudiant.compteId(), "").param("origine", origine).param("actif", "false"))
                .andExpect(status().isBadRequest());
        assertThat(actif(etudiant.compteId())).isTrue();
    }

    @Test
    void leChampActifEstObligatoireEtBooleen() throws Exception {
        mvc.perform(activation(etudiant.compteId(), "")).andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));
        for (String valeur : new String[]{"", "peut-etre"}) {
            mvc.perform(activation(etudiant.compteId(), "").param("actif", valeur))
                    .andExpect(status().isBadRequest()).andExpect(view().name("error/400"));
        }
        assertThat(actif(etudiant.compteId())).isTrue();
    }

    @Test
    void lesRefusHttpNEcriventRien() throws Exception {
        mvc.perform(activation("999999", "").param("actif", "false")).andExpect(status().isNotFound());
        mvc.perform(activation("abc", "").param("actif", "false")).andExpect(status().isBadRequest());
        mvc.perform(activation("0", "").param("actif", "false")).andExpect(status().isBadRequest());
        String url = "/admin/comptes/" + etudiant.compteId() + "/activation";
        mvc.perform(post(url).session(admin).param("actif", "false")).andExpect(status().isForbidden());
        MockHttpSession session = sessionSansDroit("un@example.test");
        String jeton = jeton(mvc.perform(get("/login").session(session)).andReturn());
        mvc.perform(post(url).session(session).param("_csrf", jeton).param("actif", "false"))
                .andExpect(status().isForbidden());
        assertThat(actif(etudiant.compteId())).isTrue();
    }
}
