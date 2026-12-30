package tn.iit.gestionstages.web.rest;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.CompteVue;
import tn.iit.gestionstages.web.rest.dto.response.SessionResponse;

/** Seule route REST du Jalon 4 ; les routes de suivi restent a Khaled. */
@RestController
public class SessionController {

    private final StageMetierI metier;

    public SessionController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping(value = "/api/session", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'ETUDIANT')")
    public ResponseEntity<SessionResponse> session(CsrfToken csrf) {
        CompteVue compte = metier.consulterMonCompte();
        SessionResponse reponse = new SessionResponse(compte.id(), compte.email(), compte.role(),
                new SessionResponse.CsrfResponse(csrf.getHeaderName(), csrf.getToken()));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(reponse);
    }
}
