package tn.iit.gestionstages.web.ssr;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.gestionstages.metier.StageMetierI;

/** Indicateurs des stages, calcules par le metier. */
@Controller
@RequestMapping("/admin/statistiques")
public class StatistiqueController {

    private final StageMetierI metier;

    public StatistiqueController(StageMetierI metier) {
        this.metier = metier;
    }

    // rubrique active dans la barre de navigation
    @ModelAttribute("rubrique")
    public String rubrique() {
        return "statistiques";
    }

    @GetMapping
    public String statistiques(Model model) {
        model.addAttribute("statistiques", metier.consulterStatistiques());
        return "admin/statistiques";
    }
}
