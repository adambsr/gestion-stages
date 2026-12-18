package tn.iit.gestionstages.security;

import java.io.IOException;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.stereotype.Component;

@Component
public class GestionErreursSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final AntPathRequestMatcher api = new AntPathRequestMatcher("/api/**");
    private final AuthenticationEntryPoint connexion = new LoginUrlAuthenticationEntryPoint("/login");

    public GestionErreursSecurite(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {
        if (api.matches(request)) {
            json(response, 401, "NON_AUTHENTIFIE", "Une authentification est nécessaire.");
        } else {
            connexion.commence(request, response, exception);
        }
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        if (!api.matches(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            json(response, 401, "NON_AUTHENTIFIE", "Une authentification est nécessaire.");
        } else if (exception instanceof CsrfException) {
            json(response, 403, "CSRF_INVALIDE", "Le jeton CSRF est absent ou invalide.");
        } else {
            json(response, 403, "ACCES_INTERDIT", "Accès interdit.");
        }
    }

    private void json(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");
        objectMapper.writeValue(response.getOutputStream(), new ErreurSecurite(status, code, message, Map.of()));
    }

    private record ErreurSecurite(int status, String code, String message, Map<String, String> champs) {}
}
