package tn.iit.gestionstages.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public record ConnexionJwtTest(Cookie cookie, String entete, String jeton) {
    private static final String CSRF = "/api/auth/csr/csrf";
    private static final String LOGIN = "/api/auth/csr/login";

    public static ConnexionJwtTest ouvrir(MockMvc mvc, ObjectMapper json, String email, String motDePasse) throws Exception {
        SecurityContextHolder.clearContext();
        var avant = mvc.perform(get(CSRF).servletPath(CSRF)).andExpect(status().isOk()).andReturn().getResponse();
        var jetonAnonyme = json.readTree(avant.getContentAsByteArray());
        var connexion = mvc.perform(post(LOGIN).servletPath(LOGIN)
                        .cookie(avant.getCookie("GESTION_STAGES_CSR_CSRF"))
                        .header(jetonAnonyme.get("headerName").asText(), jetonAnonyme.get("token").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", email, "motDePasse", motDePasse))))
                .andExpect(status().isOk()).andReturn();
        assertThat(connexion.getRequest().getSession(false)).isNull();
        Cookie jwt = connexion.getResponse().getCookie("GESTION_STAGES_CSR");
        var apres = mvc.perform(get(CSRF).servletPath(CSRF).cookie(jwt)).andExpect(status().isOk()).andReturn();
        var jeton = json.readTree(apres.getResponse().getContentAsByteArray());
        return new ConnexionJwtTest(jwt, jeton.get("headerName").asText(), jeton.get("token").asText());
    }
}
