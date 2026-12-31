package tn.iit.gestionstages.web.ssr.auth;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.iit.gestionstages.security.CompteUserDetailsService;
import tn.iit.gestionstages.security.ComptePrincipal;
import tn.iit.gestionstages.web.GestionErreursSecurite;

/** Enregistre uniquement dans SecurityFilterChain, jamais comme filtre servlet autonome. */
class CompteActifFilter extends OncePerRequestFilter {

    private final CompteUserDetailsService comptes;
    private final GestionErreursSecurite erreurs;
    private final SecurityContextLogoutHandler deconnexion = new SecurityContextLogoutHandler();
    private final CookieClearingLogoutHandler cookies = new CookieClearingLogoutHandler("JSESSIONID");

    CompteActifFilter(CompteUserDetailsService comptes, GestionErreursSecurite erreurs) {
        this.comptes = comptes;
        this.erreurs = erreurs;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "/login".equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken) && !compteValide(authentication)) {
            deconnexion.logout(request, response, authentication);
            cookies.logout(request, response, authentication);
            erreurs.commence(request, response, new InsufficientAuthenticationException("Session indisponible."));
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean compteValide(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof ComptePrincipal principal) || principal.getCompteId() == null) {
            return false;
        }
        Set<String> autorites = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        return comptes.chargerActif(principal.getCompteId())
                .filter(courant -> courant.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet()).equals(autorites)).isPresent();
    }
}
