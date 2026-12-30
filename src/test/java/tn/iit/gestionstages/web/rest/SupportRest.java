package tn.iit.gestionstages.web.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.iit.gestionstages.support.ConnexionJwtTest;
import tn.iit.gestionstages.support.MetierTestSupport;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:rest;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000")
@AutoConfigureMockMvc
abstract class SupportRest extends MetierTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    ConnexionJwtTest ouvrirJwt(String email) throws Exception {
        return ConnexionJwtTest.ouvrir(mvc, json, email, MOT_DE_PASSE);
    }

    ResultActions envoyer(ConnexionJwtTest connexion, MockHttpServletRequestBuilder requete) throws Exception {
        return mvc.perform(requete.cookie(connexion.cookie()).accept(MediaType.APPLICATION_JSON)
                .header(connexion.entete(), connexion.jeton()));
    }

    ResultActions envoyer(ConnexionJwtTest connexion, MockHttpServletRequestBuilder requete, String corps) throws Exception {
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
}
