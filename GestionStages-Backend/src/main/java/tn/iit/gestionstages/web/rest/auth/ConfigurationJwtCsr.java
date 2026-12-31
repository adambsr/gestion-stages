package tn.iit.gestionstages.web.rest.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import tn.iit.gestionstages.security.CompteUserDetailsService;
import tn.iit.gestionstages.web.rest.dto.response.ErreurRestResponse;

@Configuration
class ConfigurationJwtCsr {
    static final String LOGIN_API = "/api/auth/csr/login";
    static final String CSRF_API = "/api/auth/csr/csrf";
    static final String LOGOUT_API = "/api/auth/csr/logout";
    private final boolean httpLocal;

    ConfigurationJwtCsr(Environment environnement) {
        httpLocal = environnement.getProperty("gestion-stages.csr.http-local", Boolean.class, false);
        String adresse = environnement.getProperty("server.address", "");
        boolean boucleLocale = Set.of("127.0.0.1", "::1").contains(adresse);
        // Compose écoute dans le conteneur et publie le port sur la boucle locale de l'hôte.
        boolean conteneurLocal = "0.0.0.0".equals(adresse) && environnement.acceptsProfiles(Profiles.of("docker"));
        if (httpLocal && !boucleLocale && !conteneurLocal) {
            throw new IllegalStateException("Le mode HTTP CSR exige une adresse de boucle locale ou le profil Docker local.");
        }
    }

    @Bean
    CsrfCsr csrfCsr() {
        return new CsrfCsr();
    }

    @Bean
    @Order(1)
    SecurityFilterChain securiteCsr(HttpSecurity http, JetonsCsr jetons, CsrfCsr csrfCsr,
            CompteUserDetailsService comptes, GestionErreursSecuriteRest erreurs, ObjectMapper json) throws Exception {
        var loginApi = new AntPathRequestMatcher(LOGIN_API, "POST");

        return http
                .securityMatcher("/api/**")
                .requiresChannel(canaux -> {
                    if (!httpLocal) canaux.anyRequest().requiresSecure();
                })
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, CSRF_API).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, LOGIN_API).permitAll()
                        .requestMatchers("/api/stages", "/api/stages/**").hasAnyRole("ENSEIGNANT", "ETUDIANT")
                        .requestMatchers(HttpMethod.POST, LOGOUT_API).authenticated()
                        .anyRequest().denyAll())
                // Les appels API ne chargent et ne créent aucune session HTTP.
                .sessionManagement(AbstractHttpConfigurer::disable)
                .securityContext(contexte -> contexte
                        .securityContextRepository(new NullSecurityContextRepository()).requireExplicitSave(true))
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(config -> config.authenticationEntryPoint(erreurs).accessDeniedHandler((req, rep, ex) -> {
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
                .csrf(config -> config.csrfTokenRepository(csrfCsr).csrfTokenRequestHandler(CsrfCsr.viaEntete()))
                .addFilterBefore(new FiltreJwtCsr(jetons, comptes), CsrfFilter.class)
                .build();
    }
}
