package tn.iit.gestionstages.web.ssr;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.exception.ConflitMetierException;

/** Activation et desactivation des comptes depuis les listes. */
@Controller
@RequestMapping("/admin/comptes")
public class CompteController {

    private final StageMetierI metier;

    public CompteController(StageMetierI metier) {
        this.metier = metier;
    }

    // id est l'identifiant du compte, pas celui du profil
    @PostMapping("/{id}/activation")
    public String definirActivation(@PathVariable("id") Long id, @RequestParam("actif") Boolean actif,
            @RequestParam(name = "origine", required = false) String origine, RedirectAttributes redirection) {
        String retour = pageRetour(origine); // refuse une origine inconnue avant toute ecriture
        try {
            metier.definirActivationCompte(id, actif);
            redirection.addFlashAttribute("succes", actif ? "Le compte a été activé." : "Le compte a été désactivé.");
        } catch (ConflitMetierException ex) {
            redirection.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:" + retour;
    }

    private String pageRetour(String origine) {
        if (origine == null) {
            return "/admin";
        }
        return switch (origine) {
            case "etudiants" -> "/admin/etudiants";
            case "enseignants" -> "/admin/enseignants";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        };
    }
}
