package tn.iit.gestionstages.web.ssr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tn.iit.gestionstages.support.MetierTestSupport;

/** Connexion par le vrai formulaire et services reels sur H2, communs aux tests SSR. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:ssr;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000")
@AutoConfigureMockMvc
abstract class SsrTestSupport extends MetierTestSupport {

    @Autowired protected MockMvc mvc;

    @BeforeEach
    void preparerHttp() {
        deconnecter();
    }

    protected void deconnecter() {
        TestSecurityContextHolder.clearContext();
        SecurityContextHolder.clearContext();
    }

    protected MockHttpSession sessionSansDroit(String email) {
        deconnecter();
        connecter(comptes.findByEmailIgnoreCase(email).orElseThrow().getId());
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                SecurityContextHolder.getContext());
        deconnecter();
        return session;
    }

    protected MockHttpSession login(String email) throws Exception {
        deconnecter();
        MvcResult page = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        MvcResult resultat = mvc.perform(post("/login")
                        .session((MockHttpSession) page.getRequest().getSession(false))
                        .param("username", email).param("password", MOT_DE_PASSE).param("_csrf", jeton(page)))
                .andExpect(status().isFound()).andReturn();
        assertThat(resultat.getResponse().getRedirectedUrl()).isNotEqualTo("/login?error");
        return (MockHttpSession) resultat.getRequest().getSession(false);
    }

    protected String jeton(MvcResult page) {
        return ((CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName())).getToken();
    }
}
