package tn.iit.gestionstages.web.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tn.iit.gestionstages.support.MetierTestSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "server.address=127.0.0.1",
        "spring.datasource.url=jdbc:h2:mem:csr-jwt-rest;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000"
})
@AutoConfigureMockMvc
class CsrJwtRestTest extends MetierTestSupport {
    private static final String CSRF = "/api/auth/csr/csrf";
    private static final String LOGIN = "/api/auth/csr/login";
    private static final String LOGOUT = "/api/auth/csr/logout";
    private static final String COOKIE = "GESTION_STAGES_CSR";
    private static final String COOKIE_CSRF = "GESTION_STAGES_CSR_CSRF";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void jwtEtSessionSsrRestentIndependants() throws Exception {
        Scenario s = scenario(true);
        SecurityContextHolder.clearContext();
        MockHttpSession session = ouvrirSsr();
        mvc.perform(get("/admin/stages").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/stages").servletPath("/api/stages").session(session))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("NON_AUTHENTIFIE"));
        mvc.perform(get("/csr/connexion.html")).andExpect(status().isOk());
        mvc.perform(get("/csr/enseignant.html"))
                .andExpect(redirectedUrl("http://localhost/csr/connexion.html"));

        var avant = jetonAnonyme();
        var connexion = connecter(s.enseignant().email(), avant);
        Cookie jwt = connexion.getResponse().getCookie(COOKIE);
        assertThat(jwt).isNotNull();
        assertThat(connexion.getRequest().getSession(false)).isNull();
        String sessionId = session.getId();
        mvc.perform(get("/csr/enseignant.html").session(session)
                        .cookie(jwt, new Cookie("JSESSIONID", sessionId)))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("JSESSIONID"))
                .andExpect(cookie().doesNotExist(COOKIE_CSRF));
        assertThat(session.getId()).isEqualTo(sessionId);
        mvc.perform(get("/csr/enseignant.html").cookie(jwt)).andExpect(status().isOk());
        mvc.perform(get("/csr/etudiant.html").cookie(jwt)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/stages").cookie(jwt)).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/api/stages").servletPath("/api/stages").cookie(jwt))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(s.stage().id().intValue()));

        String reunions = "/api/stages/" + s.stage().id() + "/reunions";
        String corps = "{\"dateHeure\":\"2027-03-12T10:30:00\",\"objet\":\"Point UML\"}";
        mvc.perform(post(reunions).servletPath(reunions).contentType("application/json").content(corps))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(reunions).servletPath(reunions).cookie(jwt).contentType("application/json").content(corps))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALIDE"));
        mvc.perform(post(reunions).servletPath(reunions).cookie(jwt, avant.cookie())
                        .header("X-CSRF-TOKEN", avant.token()).contentType("application/json").content(corps))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALIDE"));
        String jeton = jetonAuthentifie(jwt);
        mvc.perform(post(reunions).servletPath(reunions).cookie(jwt).param("_csrf", jeton)
                        .contentType("application/json").content(corps))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALIDE"));
        mvc.perform(post(reunions).servletPath(reunions).cookie(jwt).header("X-CSRF-TOKEN", jeton)
                        .contentType("application/json").content(corps))
                .andExpect(status().isCreated());

        mvc.perform(post(LOGOUT).servletPath(LOGOUT).cookie(jwt).header("X-CSRF-TOKEN", jeton))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge(COOKIE, 0));
        mvc.perform(get("/api/stages").servletPath("/api/stages").cookie(jwt))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/stages").session(session)).andExpect(status().isOk());
    }

    @Test
    void loginProtegeAccepteAdminEtRefuseJwtAltere() throws Exception {
        Scenario s = scenario(true);
        SecurityContextHolder.clearContext();
        mvc.perform(post(LOGIN).servletPath(LOGIN).contentType("application/json")
                        .content(identifiants(s.etudiant().email())))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALIDE"));
        var csrf = jetonAnonyme();
        var admin = connecter("admin@example.test", csrf);
        assertThat(contenu(admin).get("role").asText()).isEqualTo("ADMIN");
        mvc.perform(get("/csr/admin/stages.html").cookie(admin.getResponse().getCookie(COOKIE)))
                .andExpect(status().isOk());
        csrf = jetonAnonyme();
        var connexion = connecter(s.etudiant().email(), csrf);
        assertThat(contenu(connexion).get("role").asText()).isEqualTo("ETUDIANT");
        var jwt = connexion.getResponse().getCookie(COOKIE);
        String valeur = jwt.getValue();
        String altere = valeur.substring(0, valeur.lastIndexOf('.') + 1) + "A".repeat(43);
        mvc.perform(get("/api/stages").servletPath("/api/stages").cookie(new Cookie(COOKIE, altere)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("NON_AUTHENTIFIE"));
    }

    private MvcResult connecter(String email, Challenge csrf) throws Exception {
        MvcResult resultat = mvc.perform(post(LOGIN).servletPath(LOGIN).secure(true)
                        .cookie(csrf.cookie()).header("X-CSRF-TOKEN", csrf.token())
                        .contentType("application/json").content(identifiants(email)))
                .andExpect(status().isOk()).andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(cookie().secure(COOKIE, true)).andExpect(cookie().sameSite(COOKIE, "Lax"))
                .andReturn();
        assertThat(resultat.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .anyMatch(entete -> entete.startsWith(COOKIE_CSRF + "=") && entete.contains("Max-Age=0"));
        return resultat;
    }

    private MockHttpSession ouvrirSsr() throws Exception {
        MvcResult formulaire = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        var token = (CsrfToken) formulaire.getRequest().getAttribute(CsrfToken.class.getName());
        MvcResult connexion = mvc.perform(post("/login")
                        .session((MockHttpSession) formulaire.getRequest().getSession(false))
                        .param("username", "admin@example.test").param("password", MOT_DE_PASSE)
                        .param(token.getParameterName(), token.getToken()))
                .andExpect(redirectedUrl("/admin/stages")).andReturn();
        return (MockHttpSession) connexion.getRequest().getSession(false);
    }

    private Challenge jetonAnonyme() throws Exception {
        MvcResult resultat = mvc.perform(get(CSRF).servletPath(CSRF)).andExpect(status().isOk())
                .andExpect(cookie().httpOnly(COOKIE_CSRF, true)).andReturn();
        assertThat(resultat.getRequest().getSession(false)).isNull();
        return new Challenge(resultat.getResponse().getCookie(COOKIE_CSRF), contenu(resultat).get("token").asText());
    }

    private String jetonAuthentifie(Cookie jwt) throws Exception {
        var resultat = mvc.perform(get(CSRF).servletPath(CSRF).cookie(jwt)).andExpect(status().isOk()).andReturn();
        return contenu(resultat).get("token").asText();
    }

    private String identifiants(String email) throws Exception {
        return json.writeValueAsString(java.util.Map.of("email", email, "motDePasse", MOT_DE_PASSE));
    }

    private JsonNode contenu(MvcResult resultat) throws Exception {
        return json.readTree(resultat.getResponse().getContentAsByteArray());
    }

    private record Challenge(Cookie cookie, String token) {}
}
