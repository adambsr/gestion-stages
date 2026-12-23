package tn.iit.gestionstages.web.ssr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.support.MetierTestSupport;

/** Connexion reelle, layout, liste des stages et pages d'erreur, sur H2. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:navigation;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000")
@AutoConfigureMockMvc
class NavigationSsrTest extends MetierTestSupport {

    @Autowired MockMvc mvc;

    @BeforeEach
    void preparerHttp() {
        deconnecter();
    }

    private void deconnecter() {
        TestSecurityContextHolder.clearContext();
        SecurityContextHolder.clearContext();
    }

    private MockHttpSession login(String email) throws Exception {
        deconnecter();
        MvcResult page = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        MvcResult resultat = mvc.perform(post("/login")
                        .session((MockHttpSession) page.getRequest().getSession(false))
                        .param("username", email).param("password", MOT_DE_PASSE).param("_csrf", jeton(page)))
                .andExpect(status().isFound()).andReturn();
        assertThat(resultat.getResponse().getRedirectedUrl()).isNotEqualTo("/login?error");
        return (MockHttpSession) resultat.getRequest().getSession(false);
    }

    private String jeton(MvcResult page) {
        return ((CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName())).getToken();
    }

    @Test
    void laConnexionResteAutonomeEtSansCompte() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"))
                .andExpect(model().attributeDoesNotExist("compteConnecte"))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("<style>")))
                .andExpect(content().string(not(containsString("rel=\"stylesheet\""))));
    }

    @Test
    void laListeVideEstExpliciteEtDecoreeParLeLayout() throws Exception {
        mvc.perform(get("/admin/stages").session(login("admin@example.test")))
                .andExpect(status().isOk()).andExpect(view().name("admin/stages/liste"))
                .andExpect(content().string(containsString("<title>Liste des stages — GestionStages</title>")))
                .andExpect(content().string(containsString("Aucun stage enregistré.")))
                .andExpect(content().string(containsString("admin@example.test")))
                .andExpect(content().string(containsString("href=\"/admin/statistiques\"")))
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(containsString("<li class=\"active\"><a href=\"/admin/stages\">")))
                .andExpect(content().string(not(containsString("<table"))));
    }

    @Test
    void laListeAfficheLesStagesDuMetier() throws Exception {
        scenario(true);
        connecter(adminId);
        var autre = ajouterEtudiant("autre");
        metier.creerStage(stageDonnees(autre.id(), ajouterEntreprise("<b>Société</b>").id()));
        mvc.perform(get("/admin/stages").session(login("admin@example.test")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Application de suivi")))
                .andExpect(content().string(containsString("Amine Ben Ali")))
                .andExpect(content().string(containsString("IIT-etudiant")))
                .andExpect(content().string(containsString("Leila Mansour")))
                .andExpect(content().string(containsString("Non affecté")))
                .andExpect(content().string(containsString("01/02/2027")))
                .andExpect(content().string(containsString("En cours")))
                .andExpect(content().string(containsString("Planifié")))
                .andExpect(content().string(containsString("0 / 3")))
                .andExpect(content().string(containsString("&lt;b&gt;Société&lt;/b&gt;")));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ENSEIGNANT", "ETUDIANT"})
    void lesAutresRolesSontRefuses(Role role) throws Exception {
        compteFixture(role, "autre@example.test");
        mvc.perform(get("/admin/stages").session(login("autre@example.test"))).andExpect(status().isForbidden());
    }

    @Test
    void unAnonymeEstRedirigeVersLaConnexion() throws Exception {
        mvc.perform(get("/admin/stages")).andExpect(status().isFound())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    void laDeconnexionDuLayoutExigeLeJeton() throws Exception {
        MockHttpSession session = login("admin@example.test");
        MvcResult page = mvc.perform(get("/admin/stages").session(session)).andReturn();
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session).param("_csrf", jeton(page)))
                .andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void lesFeuillesDeStyleDuLayoutSontServies() throws Exception {
        MockHttpSession session = login("admin@example.test");
        mvc.perform(get("/commun/css/bootstrap.min.css").session(session)).andExpect(status().isOk());
        mvc.perform(get("/ssr/css/ssr.css").session(session)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"400,Requête invalide", "403,Accès interdit", "404,Page introuvable"})
    void lesPagesErreurSontRenduesSansSession(int statut, String titre) throws Exception {
        mvc.perform(get("/error").accept("text/html").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, statut)
                        .with(request -> {
                            request.setDispatcherType(DispatcherType.ERROR);
                            return request;
                        }))
                .andExpect(status().is(statut)).andExpect(view().name("error/" + statut))
                .andExpect(content().string(containsString("<h1>" + titre + "</h1>")));
    }
}
