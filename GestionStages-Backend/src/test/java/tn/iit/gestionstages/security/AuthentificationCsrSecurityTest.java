package tn.iit.gestionstages.security;

import java.util.stream.Stream;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.Filter;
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
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.dto.EtudiantDonnees;
import tn.iit.gestionstages.metier.dto.EtudiantVue;
import tn.iit.gestionstages.metier.dto.EnseignantVue;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.support.MetierTestSupport;
import tn.iit.gestionstages.support.ConnexionJwtTest;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securite-csr;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000")
@AutoConfigureMockMvc
@Import(AuthentificationCsrSecurityTest.RoutesTest.class)
class AuthentificationCsrSecurityTest extends MetierTestSupport {

    private static final String SONDE_API = "/api/stages/__test__/sonde";
    private static final String SONDE_ETAT = SONDE_API + "/etat";
    private static final String SONDE_REUNIONS = SONDE_API + "/reunions";
    private static final String SONDE_REUNION = SONDE_REUNIONS + "/1";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CompteUserDetailsService users;
    @Autowired RoutesTest routes;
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

    private ConnexionJwtTest jwt(Role role) throws Exception {
        String email = role == Role.ADMIN ? "admin@example.test" : role.name().toLowerCase() + "@example.test";
        if (role != Role.ADMIN) compteFixture(role, email);
        return ConnexionJwtTest.ouvrir(mvc, objectMapper, email, MOT_DE_PASSE);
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

    @Test
    void emailNormaliseEtMotDePasseConserveSesEspaces() throws Exception {
        connecter(adminId);
        EtudiantVue e = metier.ajouterEtudiant(new EtudiantDonnees("MAT", "Nom", "Prenom",
                "etudiant@example.test", "GL3"), " mot-de-passe ");
        ConnexionJwtTest connexion = ConnexionJwtTest.ouvrir(mvc, objectMapper, " ETUDIANT@EXAMPLE.TEST ", " mot-de-passe ");
        mvc.perform(get("/api/stages").servletPath("/api/stages").cookie(connexion.cookie())).andExpect(status().isOk());
        assertThat(users.loadUserByUsername(" ETUDIANT@EXAMPLE.TEST ").getUsername()).isEqualTo(e.email());
    }

    static Stream<Arguments> matriceRoles() {
        return Stream.of(Role.values()).flatMap(role -> Stream.of(
                Arguments.of(role, SONDE_API, role != Role.ADMIN),
                Arguments.of(role, SONDE_ETAT, role != Role.ADMIN)));
    }

    @ParameterizedTest
    @MethodSource("matriceRoles")
    void chaineAppliqueLaMatriceDesRoles(Role role, String chemin, boolean autorise) throws Exception {
        ResultActions resultat = mvc.perform(get(chemin).servletPath(chemin).cookie(jwt(role).cookie()));
        if (autorise) {
            resultat.andExpect(status().isOk()).andExpect(content().string("sonde"));
        } else {
            erreur(resultat, 403, "ACCES_INTERDIT");
        }
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void chaineProtegeLaRouteRacineApiStagesSansControleurDeSonde(Role role) throws Exception {
        var connexion = jwt(role);
        MockHttpServletRequest request = new MockHttpServletRequest(
                mvc.getDispatcherServlet().getServletContext(), "GET", "/api/stages");
        request.setServletPath("/api/stages");
        request.setCookies(connexion.cookie());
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
    @ValueSource(strings = {"application/json", "text/html"})
    void apiAnonymeResteJsonQuelQueSoitAccept(String accept) throws Exception {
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
        assertThat(routes.mutations).isZero();
    }

    @ParameterizedTest
    @MethodSource("mutations")
    void mutationsExigentLeJetonDuJwt(HttpMethod methode, String chemin) throws Exception {
        var connexion = jwt(Role.ENSEIGNANT);
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).cookie(connexion.cookie())), 403, "CSRF_INVALIDE");
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).cookie(connexion.cookie())
                .header(connexion.entete(), "incorrect")), 403, "CSRF_INVALIDE");
        var autre = jwt(Role.ETUDIANT);
        erreur(mvc.perform(request(methode, chemin).servletPath(chemin).cookie(connexion.cookie())
                .header(connexion.entete(), autre.jeton())), 403, "CSRF_INVALIDE");
        assertThat(routes.mutations).isZero();
        mvc.perform(request(methode, chemin).servletPath(chemin).cookie(connexion.cookie())
                .header(connexion.entete(), connexion.jeton())).andExpect(status().isOk());
        assertThat(routes.mutations).isEqualTo(1);
    }

    @Test
    void jwtReelsConserventLesControlesMetierEtLaReaffectation() throws Exception {
        Scenario s = scenario(true);
        EnseignantVue nouveau = ajouterEnseignant("nouveau");
        EtudiantVue autre = ajouterEtudiant("autre");
        var ancien = ConnexionJwtTest.ouvrir(mvc, objectMapper, s.enseignant().email(), MOT_DE_PASSE);
        var suivant = ConnexionJwtTest.ouvrir(mvc, objectMapper, nouveau.email(), MOT_DE_PASSE);
        var proprietaire = ConnexionJwtTest.ouvrir(mvc, objectMapper, s.etudiant().email(), MOT_DE_PASSE);
        var etranger = ConnexionJwtTest.ouvrir(mvc, objectMapper, autre.email(), MOT_DE_PASSE);
        String chemin = "/api/stages/" + s.stage().id();
        mvc.perform(get(chemin).servletPath(chemin).cookie(ancien.cookie())).andExpect(status().isOk());
        erreur(mvc.perform(get(chemin).servletPath(chemin).cookie(etranger.cookie())), 403, "ACCES_INTERDIT");
        connecter(adminId);
        metier.affecterEncadrant(s.stage().id(), nouveau.id());
        deconnecter();
        erreur(mvc.perform(get(chemin).servletPath(chemin).cookie(ancien.cookie())), 403, "ACCES_INTERDIT");
        mvc.perform(get(chemin).servletPath(chemin).cookie(suivant.cookie()))
                .andExpect(jsonPath("$.enseignantId").value(nouveau.id()));
        mvc.perform(get(chemin).servletPath(chemin).cookie(proprietaire.cookie()))
                .andExpect(jsonPath("$.etudiantId").value(s.etudiant().id()));
    }


    /** Sondes de filtres aux chemins reserves, sans collision avec les controleurs metier. */
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class RoutesTest {
        private int mutations;

        @GetMapping({SONDE_API, SONDE_ETAT})
        String lecture() {
            return "sonde";
        }

        @RequestMapping(path = {SONDE_REUNIONS, SONDE_REUNION},
                method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE})
        String mutation() {
            mutations++;
            return "sonde";
        }
    }
}
