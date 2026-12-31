package tn.iit.gestionstages.web.rest.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.function.Supplier;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;

class CsrfCsr implements CsrfTokenRepository {
    private final CookieCsrfTokenRepository anonyme = new CookieCsrfTokenRepository();

    CsrfCsr() {
        anonyme.setCookieName("GESTION_STAGES_CSR_CSRF");
        anonyme.setHeaderName("X-CSRF-TOKEN");
        anonyme.setCookieCustomizer(cookie -> cookie.httpOnly(true).sameSite("Strict"));
    }

    @Override
    public CsrfToken generateToken(HttpServletRequest requete) {
        return anonyme.generateToken(requete);
    }

    @Override
    public void saveToken(CsrfToken jeton, HttpServletRequest requete, HttpServletResponse reponse) {
        if (jeton == null || FiltreJwtCsr.jetonCourant(requete) == null) {
            anonyme.saveToken(jeton, requete, reponse);
        }
    }

    @Override
    public CsrfToken loadToken(HttpServletRequest requete) {
        var jwt = FiltreJwtCsr.jetonCourant(requete);
        return jwt == null ? anonyme.loadToken(requete) : new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", jwt.csrf());
    }

    static CsrfTokenRequestHandler viaEntete() {
        var masque = new XorCsrfTokenRequestAttributeHandler();
        return new CsrfTokenRequestHandler() {
            @Override
            public void handle(HttpServletRequest requete, HttpServletResponse reponse, Supplier<CsrfToken> jeton) {
                masque.handle(requete, reponse, jeton);
            }

            @Override
            public String resolveCsrfTokenValue(HttpServletRequest requete, CsrfToken jeton) {
                if (requete.getHeader(jeton.getHeaderName()) == null) return null;
                return masque.resolveCsrfTokenValue(requete, jeton);
            }
        };
    }
}
