package tn.iit.gestionstages.web.ssr;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Page de connexion et redirections d'accueil. */
@Controller
public class AccueilController {

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    @PreAuthorize("isAuthenticated()")
    public String accueil() {
        return "redirect:/admin/stages";
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public String administration() {
        return "redirect:/admin/stages";
    }
}
