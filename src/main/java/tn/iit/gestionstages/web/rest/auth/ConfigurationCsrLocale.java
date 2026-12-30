package tn.iit.gestionstages.web.rest.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import tn.iit.gestionstages.repository.CompteRepository;
import tn.iit.gestionstages.security.GestionErreursSecurite;
import tn.iit.gestionstages.web.rest.dto.response.ErreurRestResponse;

@Configuration
@Profile("csr-jwt-local")
class ConfigurationCsrLocale {
    static final String LOGIN_API = "/api/auth/csr/login";
    static final String CSRF_API = "/api/auth/csr/csrf";
    static final String LOGOUT_API = "/api/auth/csr/logout";
    private static final String LOGIN_PAGE = "/csr/connexion.html";
    private static final String BOOTSTRAP = "/commun/css/bootstrap.min.css";
    private static final String THEME = "/ssr/css/ssr.css";

    ConfigurationCsrLocale(Environment environnement) {
        String adresse = environnement.getProperty("server.address", "");
        if (!Set.of("127.0.0.1", "::1").contains(adresse)) {
            throw new IllegalStateException("csr-jwt-local exige server.address=127.0.0.1 ou ::1.");
        }
    }

    @Bean
    CsrfCsr csrfCsr() {
        return new CsrfCsr();
    }

    @Bean
    @Order(1)
    SecurityFilterChain securiteCsrLocale(HttpSecurity http, JetonsCsr jetons, CsrfCsr csrfCsr,
            CompteRepository comptes, GestionErreursSecurite erreurs, ObjectMapper json) throws Exception {
        var connexion = new LoginUrlAuthenticationEntryPoint(LOGIN_PAGE);
        var api = new AntPathRequestMatcher("/api/**");
        var loginApi = new AntPathRequestMatcher(LOGIN_API, "POST");

        return http
                .securityMatcher("/csr/**", "/api/auth/csr/**", "/api/stages", "/api/stages/**", BOOTSTRAP, THEME)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, LOGIN_PAGE, CSRF_API, "/csr/js/**", "/csr/css/**",
                                BOOTSTRAP, THEME).permitAll()
                        .requestMatchers(HttpMethod.POST, LOGIN_API).permitAll()
                        .requestMatchers("/csr/enseignant.html").hasRole("ENSEIGNANT")
                        .requestMatchers("/csr/etudiant.html").hasRole("ETUDIANT")
                        .requestMatchers("/api/stages", "/api/stages/**", LOGOUT_API)
                        .hasAnyRole("ENSEIGNANT", "ETUDIANT")
                        .anyRequest().denyAll())
                // Une stratégie de session ne doit pas renouveler le JSESSIONID du SSR lors d'un appel CSR.
                .sessionManagement(AbstractHttpConfigurer::disable)
                .securityContext(contexte -> contexte
                        .securityContextRepository(new NullSecurityContextRepository()).requireExplicitSave(true))
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(config -> config.authenticationEntryPoint((req, rep, ex) -> {
                    if (api.matches(req)) erreurs.commence(req, rep, ex);
                    else connexion.commence(req, rep, ex);
                }).accessDeniedHandler((req, rep, ex) -> {
                    if (loginApi.matches(req) && ex instanceof CsrfException) {
                        rep.setStatus(403);
                        rep.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        rep.setHeader("Cache-Control", "no-store");
                        json.writeValue(rep.getOutputStream(),
                                new ErreurRestResponse(403, "CSRF_INVALIDE", "Jeton CSRF invalide.", Map.of()));
                    } else {
                        erreurs.handle(req, rep, ex);
                    }
                }))
                .csrf(config -> config.csrfTokenRepository(csrfCsr))
                .addFilterBefore(new FiltreJwtCsr(jetons, comptes), CsrfFilter.class)
                .build();
    }
}
