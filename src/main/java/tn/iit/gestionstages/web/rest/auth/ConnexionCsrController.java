package tn.iit.gestionstages.web.rest.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.security.ComptePrincipal;
import tn.iit.gestionstages.web.rest.dto.response.ErreurRestResponse;

@RestController
@Profile("csr-jwt-local")
class ConnexionCsrController {
    private final DaoAuthenticationProvider authentification;
    private final JetonsCsr jetons;
    private final CsrfCsr csrf;

    ConnexionCsrController(DaoAuthenticationProvider authentification, JetonsCsr jetons, CsrfCsr csrf) {
        this.authentification = authentification;
        this.jetons = jetons;
        this.csrf = csrf;
    }

    @GetMapping(value = ConfigurationCsrLocale.CSRF_API, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<JetonCsrfResponse> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new JetonCsrfResponse(token.getHeaderName(), token.getToken()));
    }

    @PostMapping(value = ConfigurationCsrLocale.LOGIN_API,
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<ConnexionResponse> login(@Valid @RequestBody ConnexionRequest donnees,
            HttpServletRequest requete, HttpServletResponse reponse) {
        if (donnees.motDePasse().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Identifiants invalides.");
        }
        var identite = authentification.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(donnees.email(), donnees.motDePasse()));
        ComptePrincipal compte = (ComptePrincipal) identite.getPrincipal();
        Role role = identite.getAuthorities().stream().map(autorite -> autorite.getAuthority())
                .filter(autorite -> autorite.equals("ROLE_ENSEIGNANT") || autorite.equals("ROLE_ETUDIANT"))
                .map(autorite -> Role.valueOf(autorite.substring("ROLE_".length())))
                .findFirst().orElseThrow(() -> new BadCredentialsException("Identifiants invalides."));
        compte.eraseCredentials();
        String jeton = jetons.emettre(compte.getCompteId(), role);
        var precedent = FiltreJwtCsr.jetonCourant(requete);
        if (precedent != null) jetons.revoquer(precedent);
        csrf.saveToken(null, requete, reponse);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, FiltreJwtCsr.cookie(requete, jeton, JetonsCsr.DUREE).toString())
                .body(new ConnexionResponse(role));
    }

    @PostMapping(ConfigurationCsrLocale.LOGOUT_API)
    ResponseEntity<Void> logout(HttpServletRequest requete, HttpServletResponse reponse) {
        jetons.revoquer(FiltreJwtCsr.jetonCourant(requete));
        csrf.saveToken(null, requete, reponse);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, FiltreJwtCsr.cookie(requete, "", Duration.ZERO).toString()).build();
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ErreurRestResponse> connexionRefusee() {
        return ResponseEntity.status(401).cacheControl(CacheControl.noStore())
                .body(new ErreurRestResponse(401, "NON_AUTHENTIFIE", "Identifiants invalides.", Map.of()));
    }

    record ConnexionRequest(@NotBlank @Email @Size(max = 150) String email,
                           @NotBlank @Size(max = 72) String motDePasse) {}

    record ConnexionResponse(Role role) {}

    record JetonCsrfResponse(String headerName, String token) {}
}
