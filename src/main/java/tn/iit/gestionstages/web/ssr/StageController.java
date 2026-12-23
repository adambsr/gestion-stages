package tn.iit.gestionstages.web.ssr;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.gestionstages.metier.StageMetierI;

/** Pages d'administration des stages. */
@Controller
@RequestMapping("/admin/stages")
public class StageController {

    private final StageMetierI metier;

    public StageController(StageMetierI metier) {
        this.metier = metier;
    }

    // rubrique active dans la barre de navigation
    @ModelAttribute("rubrique")
    public String rubrique() {
        return "stages";
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("stages", metier.listerStages());
        return "admin/stages/liste";
    }
}
