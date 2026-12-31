package tn.iit.gestionstages.web.ssr;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.exception.ConflitMetierException;
import tn.iit.gestionstages.metier.exception.ValidationMetierException;
import tn.iit.gestionstages.web.ssr.exception.ErreursFormulaire;
import tn.iit.gestionstages.web.ssr.form.EntrepriseForm;

/** Gestion des entreprises par l'administrateur. */
@Controller
@RequestMapping("/admin/entreprises")
public class EntrepriseController {

    private final StageMetierI metier;

    public EntrepriseController(StageMetierI metier) {
        this.metier = metier;
    }

    // seuls ces champs du formulaire sont lus
    @InitBinder("entreprise")
    public void limiterChamps(WebDataBinder binder) {
        binder.setAllowedFields("raisonSociale", "adresse", "email", "telephone");
    }

    // rubrique active dans la barre de navigation
    @ModelAttribute("rubrique")
    public String rubrique() {
        return "entreprises";
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("entreprises", metier.listerEntreprises());
        return "admin/entreprises/liste";
    }

    // afficher le formulaire de saisie d'une nouvelle entreprise
    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("entreprise", new EntrepriseForm());
        return formulaireCreation(model);
    }

    // enregistrer une nouvelle entreprise
    @PostMapping
    public String ajouter(@Valid @ModelAttribute("entreprise") EntrepriseForm entreprise, BindingResult bindingResult,
            Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                metier.ajouterEntreprise(entreprise.versDonnees());
                redirection.addFlashAttribute("succes", "L'entreprise a été ajoutée.");
                return "redirect:/admin/entreprises";
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        return formulaireCreation(model);
    }

    // afficher le formulaire de modification d'une entreprise
    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entreprise", new EntrepriseForm(metier.consulterEntreprise(id)));
        return formulaireModification(id, model);
    }

    // enregistrer les modifications d'une entreprise
    @PostMapping("/{id}/modifier")
    public String enregistrer(@PathVariable("id") Long id, @Valid @ModelAttribute("entreprise") EntrepriseForm entreprise,
            BindingResult bindingResult, Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                metier.modifierEntreprise(id, entreprise.versDonnees());
                redirection.addFlashAttribute("succes", "L'entreprise a été modifiée.");
                return "redirect:/admin/entreprises";
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        return formulaireModification(id, model);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, RedirectAttributes redirection) {
        try {
            metier.supprimerEntreprise(id);
            redirection.addFlashAttribute("succes", "L'entreprise a été supprimée.");
        } catch (ConflitMetierException ex) {
            redirection.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/entreprises";
    }

    private String formulaireCreation(Model model) {
        model.addAttribute("mode", "creation");
        return "admin/entreprises/form";
    }

    private String formulaireModification(Long id, Model model) {
        model.addAttribute("mode", "modification");
        model.addAttribute("id", id);
        return "admin/entreprises/form";
    }
}
