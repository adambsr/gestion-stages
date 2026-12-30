package tn.iit.gestionstages.web.ssr.auth;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import tn.iit.gestionstages.security.CompteUserDetailsService;
import tn.iit.gestionstages.web.GestionErreursSecurite;

@Configuration
class ConfigurationSessionSsr {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, DaoAuthenticationProvider provider,
            CompteUserDetailsService comptes, GestionErreursSecurite erreurs)
            throws Exception {
        return http
                .authenticationManager(requete -> {
                    var authentification = provider.authenticate(requete);
                    if (authentification.getAuthorities().stream()
                            .noneMatch(autorite -> "ROLE_ADMIN".equals(autorite.getAuthority()))) {
                        throw new BadCredentialsException("Identifiants invalides.");
                    }
                    if (authentification instanceof CredentialsContainer credentials) {
                        credentials.eraseCredentials();
                    }
                    return authentification;
                })
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/logout").denyAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/commun/css/**").permitAll()
                        .requestMatchers("/", "/api/session").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .formLogin(login -> login.loginPage("/login").loginProcessingUrl("/login")
                        .defaultSuccessUrl("/admin/stages", true).failureUrl("/login?error").permitAll())
                .logout(logout -> logout.logoutRequestMatcher(new AntPathRequestMatcher("/logout", "POST"))
                        .invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID")
                        .logoutSuccessUrl("/login?logout"))
                .csrf(csrf -> csrf.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.changeSessionId()))
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(erreurs).accessDeniedHandler(erreurs))
                .httpBasic(basic -> basic.disable())
                .addFilterBefore(new CompteActifFilter(comptes, erreurs), CsrfFilter.class)
                .build();
    }
}
