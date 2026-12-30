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
import tn.iit.gestionstages.security.CompteUserDetailsService;

class FiltreJwtCsr extends OncePerRequestFilter {
    private static final String COOKIE = "GESTION_STAGES_CSR";
    private static final String JETON = FiltreJwtCsr.class.getName() + ".JWT";
    private final JetonsCsr jetons;
    private final CompteUserDetailsService comptes;

    FiltreJwtCsr(JetonsCsr jetons, CompteUserDetailsService comptes) {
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
        comptes.chargerActif(jeton.compteId())
                .filter(compte -> compte.getAuthorities().stream()
                        .anyMatch(autorite -> autorite.getAuthority().equals("ROLE_" + jeton.role().name())))
                .ifPresent(principal -> {
                    var contexte = SecurityContextHolder.createEmptyContext();
                    contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                            principal, null, principal.getAuthorities()));
                    SecurityContextHolder.setContext(contexte);
                    requete.setAttribute(JETON, jeton);
                });
    }
}
