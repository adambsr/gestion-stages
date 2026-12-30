package tn.iit.gestionstages.web.ssr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.iit.gestionstages.metier.dto.EntrepriseVue;

/** CRUD des entreprises : champs facultatifs, erreurs, redirections, droits et CSRF. */
class EntrepriseSsrTest extends SsrTestSupport {

    private static final String LISTE = "/admin/entreprises";

    private MockHttpSession admin;
    private String csrf;

    @BeforeEach
    void connecterAdministrateur() throws Exception {
        admin = login("admin@example.test");
        csrf = jeton(mvc.perform(get(LISTE + "/nouveau").session(admin)).andReturn());
    }

    private EntrepriseVue entreprise(String raisonSociale) {
        connecter(adminId);
        EntrepriseVue entreprise = ajouterEntreprise(raisonSociale);
        deconnecter();
        return entreprise;
    }

    private MockHttpServletRequestBuilder formulaire(String url, String raisonSociale, String email) {
        return post(url).session(admin).param("_csrf", csrf).param("raisonSociale", raisonSociale)
                .param("adresse", "Sfax").param("email", email).param("telephone", "74 000 000");
    }

    @Test
    void laListeVideEstExplicite() throws Exception {
        mvc.perform(get(LISTE).session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/entreprises/liste"))
                .andExpect(content().string(containsString("Aucune entreprise enregistrée.")));
    }

    @Test
    void laListeEchappeLesDonneesEtSignaleLesChampsAbsents() throws Exception {
        EntrepriseVue e = entreprise("<b>Société</b>");
        mvc.perform(get(LISTE).session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;b&gt;Société&lt;/b&gt;")))
                .andExpect(content().string(containsString("Non renseigné")))
                .andExpect(content().string(containsString("href=\"/admin/entreprises/" + e.id() + "/modifier\"")))
                .andExpect(content().string(containsString("action=\"/admin/entreprises/" + e.id() + "/supprimer\"")));
    }

    @Test
    void laCreationEnregistreTousLesChampsSansCompte() throws Exception {
        long nombreComptes = comptes.count();
        mvc.perform(formulaire(LISTE, "Atlas", "contact@atlas.test")).andExpect(status().isFound())
                .andExpect(redirectedUrl(LISTE)).andExpect(flash().attribute("succes", "L'entreprise a été ajoutée."));
        connecter(adminId);
        EntrepriseVue ajoutee = metier.listerEntreprises().get(0);
        assertThat(ajoutee).isEqualTo(
                new EntrepriseVue(ajoutee.id(), "Atlas", "Sfax", "contact@atlas.test", "74 000 000"));
        assertThat(comptes.count()).isEqualTo(nombreComptes);
    }

    @Test
    void laRaisonSocialeSuffit() throws Exception {
        mvc.perform(post(LISTE).session(admin).param("_csrf", csrf).param("raisonSociale", "Atlas")
                        .param("adresse", "").param("email", "").param("telephone", ""))
                .andExpect(redirectedUrl(LISTE));
        connecter(adminId);
        assertThat(metier.listerEntreprises().get(0).email()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"'',contact@atlas.test,raisonSociale", "Atlas,pas-un-email,email"})
    void uneSaisieInvalideReafficheLeFormulaire(String raisonSociale, String email, String champ) throws Exception {
        mvc.perform(formulaire(LISTE, raisonSociale, email)).andExpect(status().isOk())
                .andExpect(view().name("admin/entreprises/form"))
                .andExpect(model().attribute("mode", "creation"))
                .andExpect(model().attributeHasFieldErrors("entreprise", champ))
                .andExpect(content().string(containsString("value=\"Sfax\"")));
        assertThat(entreprises.count()).isZero();
    }

    @Test
    void laModificationEstPrerempliePuisEnregistree() throws Exception {
        EntrepriseVue e = entreprise("Atlas");
        String url = LISTE + "/" + e.id() + "/modifier";
        mvc.perform(get(url).session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/entreprises/form"))
                .andExpect(model().attribute("mode", "modification")).andExpect(model().attribute("id", e.id()))
                .andExpect(content().string(containsString("value=\"Atlas\"")));
        mvc.perform(formulaire(url, "", "contact@atlas.test")).andExpect(status().isOk())
                .andExpect(model().attribute("mode", "modification")).andExpect(model().attribute("id", e.id()))
                .andExpect(model().attributeHasFieldErrors("entreprise", "raisonSociale"));
        mvc.perform(formulaire(url, "Atlas Sfax", "contact@atlas.test")).andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("succes", "L'entreprise a été modifiée."));
        connecter(adminId);
        assertThat(metier.consulterEntreprise(e.id()).raisonSociale()).isEqualTo("Atlas Sfax");
    }

    @Test
    void seuleUneEntrepriseSansStageEstSupprimee() throws Exception {
        Scenario s = scenario(false);
        EntrepriseVue libre = entreprise("Atlas");
        mvc.perform(post(LISTE + "/" + s.entreprise().id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("erreur", "Cette entreprise accueille encore des stages."));
        mvc.perform(post(LISTE + "/" + libre.id() + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(redirectedUrl(LISTE))
                .andExpect(flash().attribute("succes", "L'entreprise a été supprimée."));
        assertThat(entreprises.existsById(s.entreprise().id())).isTrue();
        assertThat(entreprises.existsById(libre.id())).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"999999,404", "abc,400", "0,400"})
    void lesIdentifiantsInvalidesOntLeurPageErreur(String id, int statut) throws Exception {
        mvc.perform(get(LISTE + "/" + id + "/modifier").session(admin))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
        mvc.perform(post(LISTE + "/" + id + "/supprimer").session(admin).param("_csrf", csrf))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut));
    }

    @Test
    void lesMutationsSansCsrfSontRefusees() throws Exception {
        EntrepriseVue e = entreprise("Atlas");
        for (String url : new String[]{LISTE, LISTE + "/" + e.id() + "/modifier", LISTE + "/" + e.id() + "/supprimer"}) {
            mvc.perform(post(url).session(admin).param("raisonSociale", "Autre")).andExpect(status().isForbidden());
        }
        connecter(adminId);
        assertThat(metier.listerEntreprises()).containsExactly(e);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/nouveau"})
    void unEnseignantNAccedePasALAdministration(String suite) throws Exception {
        connecter(adminId);
        ajouterEnseignant("un");
        mvc.perform(get(LISTE + suite).session(sessionSansDroit("un@example.test"))).andExpect(status().isForbidden());
    }
}
