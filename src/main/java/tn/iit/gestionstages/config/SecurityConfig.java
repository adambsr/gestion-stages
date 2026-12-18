package tn.iit.gestionstages.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import tn.iit.gestionstages.repository.CompteRepository;
import tn.iit.gestionstages.security.CompteActifFilter;
import tn.iit.gestionstages.security.CompteUserDetailsService;
import tn.iit.gestionstages.security.GestionErreursSecurite;
import tn.iit.gestionstages.security.RoleAuthenticationSuccessHandler;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public DaoAuthenticationProvider authenticationProvider(CompteUserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(users);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, DaoAuthenticationProvider provider,
            CompteRepository comptes, GestionErreursSecurite erreurs, RoleAuthenticationSuccessHandler succes)
            throws Exception {
        return http
                .authenticationProvider(provider)
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/logout").denyAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/csr/enseignant.html").hasRole("ENSEIGNANT")
                        .requestMatchers("/csr/etudiant.html").hasRole("ETUDIANT")
                        .requestMatchers("/csr/**").authenticated()
                        .requestMatchers("/api/session").hasAnyRole("ADMIN", "ENSEIGNANT", "ETUDIANT")
                        .requestMatchers("/api/stages", "/api/stages/**").hasAnyRole("ENSEIGNANT", "ETUDIANT")
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").loginProcessingUrl("/login")
                        .successHandler(succes).failureUrl("/login?error").permitAll())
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
