package tn.iit.gestionstages.web.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.iit.gestionstages.support.MetierTestSupport;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:rest;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000")
@AutoConfigureMockMvc
abstract class SupportRest extends MetierTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    Connexion ouvrirSession(String email) throws Exception {
        SecurityContextHolder.clearContext();
        MvcResult page = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        CsrfToken csrf = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
        MvcResult authentification = mvc.perform(post("/login")
                        .session((MockHttpSession) page.getRequest().getSession(false))
                        .param("username", email).param("password", MOT_DE_PASSE)
                        .param(csrf.getParameterName(), csrf.getToken()))
                .andExpect(status().isFound()).andReturn();
        MockHttpSession session = (MockHttpSession) authentification.getRequest().getSession(false);
        JsonNode token = lire(mvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk())).get("csrf");
        return new Connexion(session, token.get("headerName").asText(), token.get("token").asText());
    }

    ResultActions envoyer(Connexion connexion, MockHttpServletRequestBuilder requete) throws Exception {
        return mvc.perform(requete.session(connexion.session()).accept(MediaType.APPLICATION_JSON)
                .header(connexion.entete(), connexion.jeton()));
    }

    ResultActions envoyer(Connexion connexion, MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return envoyer(connexion, requete.contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    JsonNode lire(ResultActions resultat) throws Exception {
        return json.readTree(resultat.andReturn().getResponse().getContentAsByteArray());
    }

    ResultActions erreur(ResultActions resultat, int codeHttp, String codeErreur) throws Exception {
        return resultat.andExpect(status().is(codeHttp))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.status").value(codeHttp))
                .andExpect(jsonPath("$.code").value(codeErreur))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.champs").isMap());
    }

    record Connexion(MockHttpSession session, String entete, String jeton) {}
}
