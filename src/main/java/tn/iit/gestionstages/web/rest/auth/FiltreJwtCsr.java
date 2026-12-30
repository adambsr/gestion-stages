package tn.iit.gestionstages.web.rest.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.iit.gestionstages.repository.CompteRepository;
import tn.iit.gestionstages.security.ComptePrincipal;

class FiltreJwtCsr extends OncePerRequestFilter {
    private static final String COOKIE = "GESTION_STAGES_CSR";
    private static final String JETON = FiltreJwtCsr.class.getName() + ".JWT";
    private final JetonsCsr jetons;
    private final CompteRepository comptes;

    FiltreJwtCsr(JetonsCsr jetons, CompteRepository comptes) {
        this.jetons = jetons;
        this.comptes = comptes;
    }

    static JetonsCsr.Contenu jetonCourant(HttpServletRequest requete) {
        return (JetonsCsr.Contenu) requete.getAttribute(JETON);
    }

    static ResponseCookie cookie(HttpServletRequest requete, String valeur, Duration duree) {
        String contexte = requete.getContextPath();
        return ResponseCookie.from(COOKIE, valeur).httpOnly(true).secure(requete.isSecure()).sameSite("Lax")
                .path(contexte.isEmpty() ? "/" : contexte).maxAge(duree).build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        Cookie[] cookies = requete.getCookies();
        if (cookies != null) {
            var valeurs = Arrays.stream(cookies).filter(cookie -> COOKIE.equals(cookie.getName())).toList();
            if (valeurs.size() == 1) {
                jetons.verifier(valeurs.get(0).getValue()).ifPresent(jeton -> authentifier(requete, jeton));
            }
        }
        chaine.doFilter(requete, reponse);
    }

    private void authentifier(HttpServletRequest requete, JetonsCsr.Contenu jeton) {
        comptes.findById(Long.valueOf(jeton.sub()))
                .filter(compte -> compte.isActif() && compte.getRole() == jeton.role())
                .ifPresent(compte -> {
                    ComptePrincipal principal = new ComptePrincipal(compte);
                    principal.eraseCredentials();
                    var contexte = SecurityContextHolder.createEmptyContext();
                    contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                            principal, null, principal.getAuthorities()));
                    SecurityContextHolder.setContext(contexte);
                    requete.setAttribute(JETON, jeton);
                });
    }
}
