package tn.iit.gestionstages.web.ssr;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.security.RoleAuthenticationSuccessHandler;

/** Navigation d'authentification minimale, presentation a reprendre par Afra. */
@Controller
public class AccueilController {

    private final StageMetierI metier;

    public AccueilController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    @PreAuthorize("isAuthenticated()")
    public String accueil() {
        return "redirect:" + RoleAuthenticationSuccessHandler.destination(metier.consulterMonCompte().role());
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public String administration() {
        return "redirect:/admin/stages";
    }
}
