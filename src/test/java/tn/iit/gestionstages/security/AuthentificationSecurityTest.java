package tn.iit.gestionstages.security;

import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.dto.EtudiantDonnees;
import tn.iit.gestionstages.metier.dto.EtudiantVue;
import tn.iit.gestionstages.metier.dto.EnseignantVue;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.metier.exception.AccesInterditException;
import tn.iit.gestionstages.support.MetierTestSupport;
import tn.iit.gestionstages.web.ssr.AccueilController;
import tn.iit.gestionstages.web.ssr.auth.RoleAuthenticationSuccessHandler;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:securite;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000",
        "spring.web.resources.static-locations=classpath:/sondes-security/"
})
@AutoConfigureMockMvc
@Import(AuthentificationSecurityTest.RoutesTest.class)
class AuthentificationSecurityTest extends MetierTestSupport {

    private static final String CONTEXTE = HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
    private static final String SONDE_ADMIN = "/admin/__test__/sonde";
    private static final String SONDE_ETUDIANTS = SONDE_ADMIN + "/etudiants";
    private static final String SONDE_API = "/api/stages/__test__/sonde";
    private static final String SONDE_ETAT = SONDE_API + "/etat";
    private static final String SONDE_REUNIONS = SONDE_API + "/reunions";
    private static final String SONDE_REUNION = SONDE_REUNIONS + "/1";
    private static final String SONDE_CSR = "/csr/__test__/sonde.js";
    private static final String SONDE_COMMUN = "/commun/__test__/sonde.css";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CompteUserDetailsService users;
    @Autowired RoutesTest routes;
    @Autowired ApplicationContext context;
    @Autowired AccueilController accueil;
    @Autowired @Qualifier("springSecurityFilterChain") Filter chaineSecurite;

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

    private MockHttpSession login(String email, String motDePasse, Role role) throws Exception {
        Formulaire form = formulaire();
        MvcResult resultat = mvc.perform(post("/login").session(form.session())
                        .param("username", email).param("password", motDePasse).param("_csrf", form.token()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(RoleAuthenticationSuccessHandler.destination(role))).andReturn();
        return (MockHttpSession) resultat.getRequest().getSession(false);
    }

    private MockHttpSession login(Role role) throws Exception {
        String email = role == Role.ADMIN ? "admin@example.test" : role.name().toLowerCase() + "@example.test";
        if (role != Role.ADMIN) {
            compteFixture(role, email);
        }
        return login(email, MOT_DE_PASSE, role);
    }

    private JsonNode session(MockHttpSession session) throws Exception {
        deconnecter();
        MvcResult resultat = mvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().contentTypeCompatibleWith("application/json")).andReturn();
        return objectMapper.readTree(resultat.getResponse().getContentAsString());
    }

    private ResultActions erreur(ResultActions resultat, int status, String code) throws Exception {
        return resultat.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.champs").isEmpty())
                .andExpect(jsonPath("$.length()").value(4));
    }

    private <T> T dansSession(MockHttpSession session, Supplier<T> travail) {
        SecurityContextHolder.setContext((SecurityContext) session.getAttribute(CONTEXTE));
        try {
            return travail.get();
        } finally {
            deconnecter();
        }
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void connexionReelleEtIdentitePersistantePourLesTroisRoles(Role role) throws Exception {
        MockHttpSession session = login(role);
        JsonNode json = session(session);
        Long id = comptes.findByEmailIgnoreCase(json.get("email").asText()).orElseThrow().getId();
        assertThat(json.get("id").asLong()).isEqualTo(id);
        assertThat(json.get("role").asText()).isEqualTo(role.name());
        assertThat(json.size()).isEqualTo(4);
        assertThat(json.get("csrf").size()).isEqualTo(2);
        assertThat(json.at("/csrf/headerName").asText()).isEqualTo("X-CSRF-TOKEN");
        assertThat(json.at("/csrf/token").asText()).isNotBlank();
        SecurityContext sauvegarde = (SecurityContext) session.getAttribute(CONTEXTE);
        assertThat(sauvegarde.getAuthentication().getPrincipal()).isInstanceOf(ComptePrincipal.class);
        ComptePrincipal principal = (ComptePrincipal) sauvegarde.getAuthentication().getPrincipal();
        assertThat(principal.getCompteId()).isEqualTo(id);
        assertThat(principal.getPassword()).isNull();
        assertThat(sauvegarde.getAuthentication().getCredentials()).isNull();
        mvc.perform(get("/").session(session)).andExpect(status().isFound())
                .andExpect(redirectedUrl(RoleAuthenticationSuccessHandler.destination(role)));
        assertThat(json.toString()).doesNotContain("motDePasse", "password", "authorities", "$2a$", "$2b$");
    }

    @Test
    void emailNormaliseEtMotDePasseConserveSesEspaces() throws Exception {
        connecter(adminId);
        EtudiantVue e = metier.ajouterEtudiant(new EtudiantDonnees("MAT", "Nom", "Prenom",
                "etudiant@example.test", "GL3"), " mot-de-passe ");
        MockHttpSession session = login(" ETUDIANT@EXAMPLE.TEST ", " mot-de-passe ", Role.ETUDIANT);
        assertThat(session(session).get("id").asLong()).isEqualTo(e.compteId());
        assertThat(users.loadUserByUsername(" ETUDIANT@EXAMPLE.TEST ").getUsername()).isEqualTo(e.email());
    }

    static Stream<Arguments> matriceRoles() {
        return Stream.of(Role.values()).flatMap(role -> Stream.of(
                Arguments.of(role, SONDE_ADMIN, role == Role.ADMIN),
                Arguments.of(role, SONDE_ETUDIANTS, role == Role.ADMIN),
                Arguments.of(role, "/csr/enseignant.html", role == Role.ENSEIGNANT),
                Arguments.of(role, "/csr/etudiant.html", role == Role.ETUDIANT),
                Arguments.of(role, SONDE_CSR, true),
                Arguments.of(role, SONDE_COMMUN, true),
                Arguments.of(role, SONDE_API, role != Role.ADMIN),
                Arguments.of(role, SONDE_ETAT, role != Role.ADMIN)));
    }

    @ParameterizedTest
    @MethodSource("matriceRoles")
    void chaineAppliqueLaMatriceDesRoles(Role role, String chemin, boolean autorise) throws Exception {
        MockHttpSession session = login(role);
        ResultActions resultat = mvc.perform(get(chemin).servletPath(chemin).session(session));
        if (autorise) {
            resultat.andExpect(status().isOk());
            if (chemin.equals("/csr/enseignant.html") || chemin.equals("/csr/etudiant.html")) {
                // Les deux pages statiques conservent les URL exactes protegees par la chaine de session V1.
                resultat.andExpect(content().bytes(new ClassPathResource("sondes-security" + chemin)
                        .getContentAsByteArray()));
            } else {
                resultat.andExpect(content().string("sonde"));
            }
        } else if (chemin.startsWith("/api/")) {
            erreur(resultat, 403, "ACCES_INTERDIT");
        } else {
            resultat.andExpect(status().isForbidden());
        }
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void chaineProtegeLaRouteRacineApiStagesSansControleurDeSonde(Role role) throws Exception {
        MockHttpSession session = login(role);
        MockHttpServletRequest request = new MockHttpServletRequest(
                mvc.getDispatcherServlet().getServletContext(), "GET", "/api/stages");
        request.setServletPath("/api/stages");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        deconnecter();
        chaineSecurite.doFilter(request, response, (req, res) -> res.getWriter().write("sonde"));
        if (role == Role.ADMIN) {
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(response.getContentType()).startsWith("application/json");
            assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
            JsonNode json = objectMapper.readTree(response.getContentAsString());
            assertThat(json.size()).isEqualTo(4);
            assertThat(json.get("status").asInt()).isEqualTo(403);
            assertThat(json.get("code").asText()).isEqualTo("ACCES_INTERDIT");
            assertThat(json.get("message").asText()).isNotBlank();
            assertThat(json.get("champs").isObject()).isTrue();
            assertThat(json.get("champs").size()).isZero();
        } else {
            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(response.getContentAsString()).isEqualTo("sonde");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/admin", "/admin/stages", "/csr/enseignant.html",
            "/csr/etudiant.html", SONDE_CSR, SONDE_COMMUN})
    void pagesProtegeesRedirigentSansCreerDeRequeteSauvee(String chemin) throws Exception {
        MvcResult resultat = mvc.perform(get(chemin).servletPath(chemin.equals("/") ? "" : chemin))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("http://localhost/login")).andReturn();
        assertThat(resultat.getRequest().getSession(false)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "text/html"})
    void apiAnonymeResteJsonQuelQueSoitAccept(String accept) throws Exception {
        erreur(mvc.perform(get("/api/session").servletPath("/api/session").accept(accept)), 401, "NON_AUTHENTIFIE");
        erreur(mvc.perform(get("/api/stages").servletPath("/api/stages").accept(accept)), 401, "NON_AUTHENTIFIE");
    }

    static Stream<Arguments> mutations() {
        return Stream.of(Arguments.of(HttpMethod.POST, SONDE_REUNIONS),
                Arguments.of(HttpMethod.PUT, SONDE_REUNION),
                Arguments.of(HttpMethod.DELETE, SONDE_REUNION));
    }

    @ParameterizedTest
    @MethodSource("mutations")
    void apiAnonymeDonne401AvantDeConsidererLeCsrf(HttpMethod methode, String chemin) throws Exception {
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin)), 401, "NON_AUTHENTIFIE");
        Formulaire form = formulaire();
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).session(form.session())
                .param("_csrf", form.token())), 401, "NON_AUTHENTIFIE");
        assertThat(routes.mutations).isZero();
    }

    @ParameterizedTest
    @MethodSource("mutations")
    void mutationsExigentLeJetonDeLaBonneSession(HttpMethod methode, String chemin) throws Exception {
        MockHttpSession session = login(Role.ENSEIGNANT);
        JsonNode json = session(session);
        String header = json.at("/csrf/headerName").asText();
        String token = json.at("/csrf/token").asText();
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).session(session)), 403, "CSRF_INVALIDE");
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).session(session).header(header, "incorrect")),
                403, "CSRF_INVALIDE");
        Formulaire autre = formulaire();
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).session(session).header(header, autre.token())),
                403, "CSRF_INVALIDE");
        assertThat(routes.mutations).isZero();
        mvc.perform(request(methode, chemin).servletPath(chemin).session(session).header(header, token))
                .andExpect(status().isOk());
        assertThat(routes.mutations).isEqualTo(1);
    }

    @Test
    void connexionRenouvelleIdentifiantEtJetonSansRejouerLaDestinationInitiale() throws Exception {
        Formulaire form = formulaire();
        String ancienId = form.session().getId();
        mvc.perform(get("/csr/enseignant.html").session(form.session())).andExpect(status().isFound());
        MvcResult resultat = mvc.perform(post("/login").session(form.session()).param("username", "admin@example.test")
                        .param("password", MOT_DE_PASSE).param("_csrf", form.token()))
                .andExpect(redirectedUrl("/admin/stages")).andReturn();
        MockHttpSession session = (MockHttpSession) resultat.getRequest().getSession(false);
        assertThat(session.getId()).isNotEqualTo(ancienId);
        erreur(mvc.perform(post(SONDE_REUNIONS).servletPath(SONDE_REUNIONS).session(session)
                .header("X-CSRF-TOKEN", form.token())), 403, "CSRF_INVALIDE");
        JsonNode json = session(session);
        mvc.perform(post(SONDE_ETUDIANTS).session(session)
                .header(json.at("/csrf/headerName").asText(), json.at("/csrf/token").asText()))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"inconnu", "incorrect", "inactif"})
    void echecsDeConnexionSontGeneriques(String cas) throws Exception {
        if (cas.equals("inactif")) {
            jdbc.update("update compte set actif = false where id = ?", adminId);
        }
        Formulaire form = formulaire();
        MvcResult resultat = mvc.perform(post("/login").session(form.session())
                        .param("username", cas.equals("inconnu") ? "absent@example.test" : "admin@example.test")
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
        MockHttpSession session = login(Role.ADMIN);
        mvc.perform(post(SONDE_ETUDIANTS).session(session)).andExpect(status().isForbidden());
        assertThat(routes.mutations).isZero();
        assertThat(session(session).get("role").asText()).isEqualTo("ADMIN");
    }

    @Test
    void deconnexionEstPostAvecCsrfEtInvalideLaSession() throws Exception {
        MockHttpSession session = login(Role.ETUDIANT);
        String ancienId = session.getId();
        SecurityContext ancienContexte = (SecurityContext) session.getAttribute(CONTEXTE);
        mvc.perform(get("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        JsonNode json = session(session);
        mvc.perform(post("/logout").session(session).param("_csrf", json.at("/csrf/token").asText()))
                .andExpect(status().isFound()).andExpect(redirectedUrl("/login?logout"))
                .andExpect(cookie().maxAge("JSESSIONID", 0));
        assertThat(session.isInvalid()).isTrue();
        assertThat(ancienContexte.getAuthentication()).isNull();
        erreur(mvc.perform(get("/api/session").servletPath("/api/session")
                .cookie(new jakarta.servlet.http.Cookie("JSESSIONID", ancienId))), 401, "NON_AUTHENTIFIE");
        mvc.perform(get("/login").param("logout", "")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vous êtes déconnecté.")));
    }

    static Stream<Arguments> sessionsInvalides() {
        return Stream.of("desactivation", "suppression", "role").flatMap(action -> Stream.of(
                Arguments.of(action, "/api/session", HttpMethod.GET),
                Arguments.of(action, "/csr/etudiant.html", HttpMethod.GET),
                Arguments.of(action, SONDE_REUNIONS, HttpMethod.POST)));
    }

    @ParameterizedTest
    @MethodSource("sessionsInvalides")
    void compteModifieInvalideLaSessionAvantCsrf(String action, String chemin, HttpMethod methode) throws Exception {
        connecter(adminId);
        EtudiantVue e = ajouterEtudiant("session");
        MockHttpSession session = login(e.email(), MOT_DE_PASSE, Role.ETUDIANT);
        SecurityContext ancienContexte = (SecurityContext) session.getAttribute(CONTEXTE);
        connecter(adminId);
        if (action.equals("desactivation")) {
            metier.definirActivationCompte(e.compteId(), false);
        } else if (action.equals("suppression")) {
            metier.supprimerEtudiant(e.id());
        } else {
            jdbc.update("update compte set role = 'ADMIN' where id = ?", e.compteId());
        }
        deconnecter();
        ResultActions resultat = mvc.perform(request(methode, chemin).servletPath(chemin).session(session));
        if (chemin.startsWith("/api/")) {
            erreur(resultat, 401, "NON_AUTHENTIFIE");
        } else {
            resultat.andExpect(status().isFound()).andExpect(redirectedUrl("http://localhost/login"));
        }
        assertThat(session.isInvalid()).isTrue();
        assertThat(ancienContexte.getAuthentication()).isNull();
        assertThat(routes.mutations).isZero();
    }

    @Test
    void modificationEmailConserveIdentiteEtSession() throws Exception {
        connecter(adminId);
        EtudiantVue e = ajouterEtudiant("identite");
        MockHttpSession session = login(e.email(), MOT_DE_PASSE, Role.ETUDIANT);
        connecter(adminId);
        metier.modifierEtudiant(e.id(), new EtudiantDonnees(e.matricule(), e.nom(), e.prenom(),
                "nouveau@example.test", e.classe()));
        JsonNode json = session(session);
        assertThat(json.get("id").asLong()).isEqualTo(e.compteId());
        assertThat(json.get("email").asText()).isEqualTo("nouveau@example.test");
        assertThat(session.isInvalid()).isFalse();
    }

    @Test
    void sessionsReellesConserventLesControlesMetierEtLaReaffectation() throws Exception {
        Scenario s = scenario(true);
        EnseignantVue nouveau = ajouterEnseignant("nouveau");
        EtudiantVue autre = ajouterEtudiant("autre");
        MockHttpSession ancien = login(s.enseignant().email(), MOT_DE_PASSE, Role.ENSEIGNANT);
        MockHttpSession suivant = login(nouveau.email(), MOT_DE_PASSE, Role.ENSEIGNANT);
        MockHttpSession proprietaire = login(s.etudiant().email(), MOT_DE_PASSE, Role.ETUDIANT);
        MockHttpSession etranger = login(autre.email(), MOT_DE_PASSE, Role.ETUDIANT);
        assertThat(dansSession(ancien, () -> metier.consulterStage(s.stage().id())).id()).isEqualTo(s.stage().id());
        assertThatThrownBy(() -> dansSession(etranger, () -> metier.consulterStage(s.stage().id())))
                .isInstanceOf(AccesInterditException.class);
        connecter(adminId);
        metier.affecterEncadrant(s.stage().id(), nouveau.id());
        deconnecter();
        assertThatThrownBy(() -> dansSession(ancien, () -> metier.consulterStage(s.stage().id())))
                .isInstanceOf(AccesInterditException.class);
        assertThat(dansSession(suivant, () -> metier.consulterStage(s.stage().id())).enseignantId()).isEqualTo(nouveau.id());
        assertThat(dansSession(proprietaire, () -> metier.consulterStage(s.stage().id())).etudiantId())
                .isEqualTo(s.etudiant().id());
        // L'ancien encadrant reste authentifie, seuls ses droits sur ce stage sont retires.
        assertThat(session(ancien).get("role").asText()).isEqualTo("ENSEIGNANT");
    }

    @Test
    void annotationsDeMethodeProtegentLesEntreesHttpSansChangerLeMetier() throws Exception {
        assertThatThrownBy(accueil::accueil).isInstanceOf(AuthenticationException.class);
        MockHttpSession session = login(Role.ETUDIANT);
        assertThatThrownBy(() -> dansSession(session, accueil::administration)).isInstanceOf(AccessDeniedException.class);
        assertThat(context.getBeansOfType(InitialisationAdministrateur.class)).isEmpty();
    }

    @Test
    void navigationAdminEtChainesPartageesRestentUniques() throws Exception {
        MockHttpSession admin = login(Role.ADMIN);
        mvc.perform(get("/admin").session(admin)).andExpect(status().isFound())
                .andExpect(redirectedUrl("/admin/stages"));
        MockHttpSession etudiant = login(Role.ETUDIANT);
        mvc.perform(get("/admin").session(etudiant)).andExpect(status().isForbidden());
        assertThat(context.getBeansOfType(org.springframework.security.web.SecurityFilterChain.class)).hasSize(1);
        assertThat(context.getBeansOfType(org.springframework.security.core.userdetails.UserDetailsService.class))
                .hasSize(1).containsValue(users);
        assertThat(context.getBeansOfType(org.springframework.security.crypto.password.PasswordEncoder.class))
                .hasSize(1).containsValue(encoder);
    }

    @Test
    void contexteDeDeploiementEstRespectePourJsonEtRedirections() throws Exception {
        erreur(mvc.perform(get("/gestion/api/session").contextPath("/gestion").servletPath("/api/session")),
                401, "NON_AUTHENTIFIE");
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
        erreur(mvc.perform(get("/api/session").servletPath("/api/session").session(session)), 401, "NON_AUTHENTIFIE");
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
        erreur(mvc.perform(get("/api/session").servletPath("/api/session").header("Authorization", "Basic " + basic)),
                401, "NON_AUTHENTIFIE").andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    private record Formulaire(MockHttpSession session, String token) {}

    /** Sondes de filtres aux chemins reserves, sans collision avec les controleurs metier. */
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class RoutesTest {
        private int mutations;

        @GetMapping({SONDE_ADMIN, SONDE_ETUDIANTS, SONDE_CSR, SONDE_COMMUN, SONDE_API, SONDE_ETAT})
        String lecture() {
            return "sonde";
        }

        @RequestMapping(path = {SONDE_REUNIONS, SONDE_REUNION, SONDE_ETUDIANTS},
                method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE})
        String mutation() {
            mutations++;
            return "sonde";
        }
    }
}
