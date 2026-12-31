package tn.iit.gestionstages.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.support.ConnexionJwtTest;
import tn.iit.gestionstages.support.MetierTestSupport;
import tn.iit.gestionstages.web.ssr.AccueilController;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securite;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000")
@AutoConfigureMockMvc
@Import(AuthentificationSecurityTest.RoutesTest.class)
class AuthentificationSecurityTest extends MetierTestSupport {

    private static final String CONTEXTE = HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
    private static final String SONDE_ADMIN = "/admin/__test__/sonde";
    private static final String SONDE_ETUDIANTS = SONDE_ADMIN + "/etudiants";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired CompteUserDetailsService users;
    @Autowired RoutesTest routes;
    @Autowired ApplicationContext context;
    @Autowired AccueilController accueil;

    @BeforeEach
    void preparerHttp() {
        deconnecter();
        routes.mutations = 0;
    }

    private void deconnecter() {
        TestSecurityContextHolder.clearContext();
        SecurityContextHolder.clearContext();
    }

    private Formulaire formulaire() throws Exception {
        deconnecter();
        MvcResult resultat = mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(view().name("login")).andReturn();
        CsrfToken csrf = (CsrfToken) resultat.getRequest().getAttribute(CsrfToken.class.getName());
        assertThat(csrf).isNotNull();
        assertThat(resultat.getResponse().getContentAsString()).contains("name=\"_csrf\"", csrf.getToken());
        return new Formulaire((MockHttpSession) resultat.getRequest().getSession(false), csrf.getToken());
    }

    private MockHttpSession login(String email, String motDePasse) throws Exception {
        Formulaire form = formulaire();
        MvcResult resultat = mvc.perform(post("/login").session(form.session())
                        .param("username", email).param("password", motDePasse).param("_csrf", form.token()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/stages")).andReturn();
        return (MockHttpSession) resultat.getRequest().getSession(false);
    }

    private MockHttpSession loginAdmin() throws Exception {
        return login("admin@example.test", MOT_DE_PASSE);
    }

    @Test
    void laSessionSsrEtLeJwtCsrRestentIndependants() throws Exception {
        MockHttpSession session = loginAdmin();
        mvc.perform(get("/api/admin/stages").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NON_AUTHENTIFIE"));

        var jwt = ConnexionJwtTest.ouvrir(mvc, json, "admin@example.test", MOT_DE_PASSE);
        mvc.perform(get("/admin/stages").cookie(jwt.cookie()))
                .andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/api/admin/stages").cookie(jwt.cookie()))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("JSESSIONID"));
        mvc.perform(get("/admin/stages").session(session)).andExpect(status().isOk());
    }

    private String csrfAdmin(MockHttpSession session) throws Exception {
        deconnecter();
        MvcResult page = mvc.perform(get("/admin/stages").session(session))
                .andExpect(status().isOk()).andReturn();
        return ((CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName())).getToken();
    }

    @Test
    void connexionSsrConserveIdentiteAdmin() throws Exception {
        MockHttpSession session = loginAdmin();
        SecurityContext sauvegarde = (SecurityContext) session.getAttribute(CONTEXTE);
        assertThat(sauvegarde.getAuthentication().getPrincipal()).isInstanceOf(ComptePrincipal.class);
        ComptePrincipal principal = (ComptePrincipal) sauvegarde.getAuthentication().getPrincipal();
        assertThat(principal.getCompteId()).isEqualTo(adminId);
        assertThat(principal.getUsername()).isEqualTo("admin@example.test");
        assertThat(sauvegarde.getAuthentication().getAuthorities())
                .anyMatch(autorite -> "ROLE_ADMIN".equals(autorite.getAuthority()));
        assertThat(principal.getPassword()).isNull();
        assertThat(sauvegarde.getAuthentication().getCredentials()).isNull();
        mvc.perform(get("/").session(session)).andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/stages"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/admin", "/admin/stages"})
    void pagesProtegeesRedirigentSansCreerDeRequeteSauvee(String chemin) throws Exception {
        MvcResult resultat = mvc.perform(get(chemin).servletPath(chemin.equals("/") ? "" : chemin))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("http://localhost/login"))
                .andReturn();
        assertThat(resultat.getRequest().getSession(false)).isNull();
    }

    @Test
    void connexionRenouvelleIdentifiantEtJetonSansRejouerLaDestinationInitiale() throws Exception {
        Formulaire form = formulaire();
        String ancienId = form.session().getId();
        mvc.perform(get("/admin/statistiques").session(form.session())).andExpect(status().isFound());
        MvcResult resultat = mvc.perform(post("/login").session(form.session()).param("username", "admin@example.test")
                        .param("password", MOT_DE_PASSE).param("_csrf", form.token()))
                .andExpect(redirectedUrl("/admin/stages")).andReturn();
        MockHttpSession session = (MockHttpSession) resultat.getRequest().getSession(false);
        assertThat(session.getId()).isNotEqualTo(ancienId);
        mvc.perform(post(SONDE_ETUDIANTS).session(session).header("X-CSRF-TOKEN", form.token()))
                .andExpect(status().isForbidden());
        mvc.perform(post(SONDE_ETUDIANTS).session(session).header("X-CSRF-TOKEN", csrfAdmin(session)))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"inconnu", "incorrect", "inactif", "etudiant"})
    void echecsDeConnexionSontGeneriques(String cas) throws Exception {
        if (cas.equals("inactif")) {
            jdbc.update("update compte set actif = false where id = ?", adminId);
        }
        if (cas.equals("etudiant")) compteFixture(Role.ETUDIANT, "etudiant@example.test");
        Formulaire form = formulaire();
        String email = switch (cas) {
            case "inconnu" -> "absent@example.test";
            case "etudiant" -> "etudiant@example.test";
            default -> "admin@example.test";
        };
        MvcResult resultat = mvc.perform(post("/login").session(form.session())
                        .param("username", email)
                        .param("password", cas.equals("incorrect") ? "mauvais" : MOT_DE_PASSE)
                        .param("_csrf", form.token()))
                .andExpect(status().isFound()).andExpect(redirectedUrl("/login?error")).andReturn();
        assertThat(resultat.getRequest().getSession().getAttribute(CONTEXTE)).isNull();
        mvc.perform(get("/login").param("error", "")).andExpect(content().string(
                org.hamcrest.Matchers.containsString("Identifiants invalides.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(MOT_DE_PASSE))));
    }

    @Test
    void connexionEtFormulairesSsrExigentCsrf() throws Exception {
        Formulaire form = formulaire();
        mvc.perform(post("/login").session(form.session()).param("username", "admin@example.test")
                .param("password", MOT_DE_PASSE)).andExpect(status().isForbidden());
        mvc.perform(post("/login").session(form.session()).param("username", "admin@example.test")
                .param("password", MOT_DE_PASSE).param("_csrf", "incorrect")).andExpect(status().isForbidden());
        MockHttpSession session = loginAdmin();
        mvc.perform(post(SONDE_ETUDIANTS).session(session)).andExpect(status().isForbidden());
        assertThat(routes.mutations).isZero();
        mvc.perform(get("/admin/stages").session(session)).andExpect(status().isOk());
    }

    @Test
    void deconnexionEstPostAvecCsrfEtInvalideLaSession() throws Exception {
        MockHttpSession session = loginAdmin();
        String ancienId = session.getId();
        SecurityContext ancienContexte = (SecurityContext) session.getAttribute(CONTEXTE);
        mvc.perform(get("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session).param("_csrf", csrfAdmin(session)))
                .andExpect(status().isFound()).andExpect(redirectedUrl("/login?logout"))
                .andExpect(cookie().maxAge("JSESSIONID", 0));
        assertThat(session.isInvalid()).isTrue();
        assertThat(ancienContexte.getAuthentication()).isNull();
        mvc.perform(get("/admin/stages").cookie(new jakarta.servlet.http.Cookie("JSESSIONID", ancienId)))
                .andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/login").param("logout", "")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vous êtes déconnecté.")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"desactivation", "suppression", "role"})
    void compteModifieInvalideLaSessionAdmin(String action) throws Exception {
        MockHttpSession session = loginAdmin();
        SecurityContext ancienContexte = (SecurityContext) session.getAttribute(CONTEXTE);
        switch (action) {
            case "desactivation" -> jdbc.update("update compte set actif = false where id = ?", adminId);
            case "suppression" -> jdbc.update("delete from compte where id = ?", adminId);
            case "role" -> jdbc.update("update compte set role = 'ETUDIANT' where id = ?", adminId);
            default -> throw new IllegalArgumentException(action);
        }
        mvc.perform(get("/admin/stages").session(session)).andExpect(redirectedUrl("http://localhost/login"));
        assertThat(session.isInvalid()).isTrue();
        assertThat(ancienContexte.getAuthentication()).isNull();
    }

    @Test
    void modificationEmailConserveIdentiteEtSession() throws Exception {
        MockHttpSession session = loginAdmin();
        jdbc.update("update compte set email = 'nouveau@example.test' where id = ?", adminId);
        mvc.perform(get("/admin/stages").session(session)).andExpect(status().isOk());
        SecurityContext contexte = (SecurityContext) session.getAttribute(CONTEXTE);
        assertThat(((ComptePrincipal) contexte.getAuthentication().getPrincipal()).getCompteId()).isEqualTo(adminId);
        assertThat(session.isInvalid()).isFalse();
    }

    @Test
    void annotationsDeMethodeProtegentLesEntreesHttpSansChangerLeMetier() throws Exception {
        assertThatThrownBy(accueil::accueil).isInstanceOf(AuthenticationException.class);
        connecter(compteFixture(Role.ETUDIANT, "etudiant-methode@example.test"));
        assertThatThrownBy(accueil::administration).isInstanceOf(AccessDeniedException.class);
        deconnecter();
        assertThat(context.getBeansOfType(InitialisationAdministrateur.class)).isEmpty();
    }

    @Test
    void navigationAdminEtFournisseurPartageRestentUniques() throws Exception {
        MockHttpSession admin = loginAdmin();
        mvc.perform(get("/admin").session(admin)).andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/stages"));
        assertThat(context.getBeansOfType(org.springframework.security.web.SecurityFilterChain.class)).hasSize(2);
        assertThat(context.getBeansOfType(org.springframework.security.core.userdetails.UserDetailsService.class))
                .hasSize(1).containsValue(users);
        assertThat(context.getBeansOfType(org.springframework.security.crypto.password.PasswordEncoder.class))
                .hasSize(1).containsValue(encoder);
    }

    @Test
    void contexteDeDeploiementEstRespectePourRedirections() throws Exception {
        mvc.perform(get("/gestion/admin/stages").contextPath("/gestion").servletPath("/admin/stages"))
                .andExpect(status().isFound()).andExpect(redirectedUrl("http://localhost/gestion/login"));
        MvcResult page = mvc.perform(get("/gestion/login").contextPath("/gestion").servletPath("/login"))
                .andExpect(status().isOk()).andReturn();
        CsrfToken token = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
        mvc.perform(post("/gestion/login").contextPath("/gestion").servletPath("/login")
                        .session((MockHttpSession) page.getRequest().getSession(false))
                        .param("username", "admin@example.test").param("password", MOT_DE_PASSE)
                        .param("_csrf", token.getToken()))
                .andExpect(status().isFound()).andExpect(redirectedUrl("/gestion/admin/stages"));
    }

    @Test
    void sessionAvecPrincipalIncompatibleEstInvalidee() throws Exception {
        MockHttpSession session = new MockHttpSession();
        SecurityContext sauvegarde = SecurityContextHolder.createEmptyContext();
        sauvegarde.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "admin@example.test", null,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))));
        session.setAttribute(CONTEXTE, sauvegarde);
        mvc.perform(get("/admin/stages").session(session)).andExpect(redirectedUrl("http://localhost/login"));
        assertThat(session.isInvalid()).isTrue();
        assertThat(sauvegarde.getAuthentication()).isNull();
    }

    @Test
    void vue403EstRendueParLeDispatchErreurEtHttpBasicNeConnectePas() throws Exception {
        mvc.perform(get("/error").with(request -> {
                    request.setDispatcherType(DispatcherType.ERROR);
                    return request;
                })
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403).accept("text/html"))
                .andExpect(status().isForbidden()).andExpect(view().name("error/403"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Accès interdit")));
        String basic = java.util.Base64.getEncoder().encodeToString(
                ("admin@example.test:" + MOT_DE_PASSE).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(get("/admin/stages").header("Authorization", "Basic " + basic))
                .andExpect(redirectedUrl("http://localhost/login")).andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    private record Formulaire(MockHttpSession session, String token) {}

    /** Sondes de filtres aux chemins reserves, sans collision avec les controleurs metier. */
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class RoutesTest {
        private int mutations;

        @GetMapping({SONDE_ADMIN, SONDE_ETUDIANTS})
        String lecture() {
            return "sonde";
        }

        @RequestMapping(path = SONDE_ETUDIANTS, method = RequestMethod.POST)
        String mutation() {
            mutations++;
            return "sonde";
        }
    }
}
