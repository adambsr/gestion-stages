package tn.iit.gestionstages.web.ssr.auth;

import java.io.IOException;
import java.util.Arrays;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tn.iit.gestionstages.metier.enums.Role;

@Component
public class RoleAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final DefaultRedirectStrategy redirection = new DefaultRedirectStrategy();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        Role role = Arrays.stream(Role.values())
                .filter(r -> authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + r.name())))
                .findFirst().orElseThrow(() -> new ServletException("Rôle authentifié indisponible."));
        redirection.sendRedirect(request, response, destination(role));
    }

    public static String destination(Role role) {
        return switch (role) {
            case ADMIN -> "/admin/stages";
            case ENSEIGNANT -> "/csr/enseignant.html";
            case ETUDIANT -> "/csr/etudiant.html";
        };
    }
}
