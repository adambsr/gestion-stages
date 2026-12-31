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
import tn.iit.gestionstages.web.ssr.form.EnseignantForm;

/** Gestion des enseignants par l'administrateur. */
@Controller
@RequestMapping("/admin/enseignants")
public class EnseignantController {

    private final StageMetierI metier;

    public EnseignantController(StageMetierI metier) {
        this.metier = metier;
    }

    // seuls ces champs sont lus ; les mots de passe sont ignores en modification
    @InitBinder("enseignant")
    public void limiterChamps(WebDataBinder binder, @PathVariable(name = "id", required = false) Long id) {
        if (id == null) {
            binder.setAllowedFields("nom", "prenom", "email", "specialite",
                    "motDePasseInitial", "confirmationMotDePasse");
        } else {
            binder.setAllowedFields("nom", "prenom", "email", "specialite");
        }
    }

    // rubrique active dans la barre de navigation
    @ModelAttribute("rubrique")
    public String rubrique() {
        return "enseignants";
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("enseignants", metier.listerEnseignants());
        return "admin/enseignants/liste";
    }

    // afficher le formulaire de saisie d'un nouvel enseignant
    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("enseignant", new EnseignantForm());
        return formulaireCreation(model);
    }

    // enregistrer un nouvel enseignant et son compte
    @PostMapping
    public String ajouter(@Valid @ModelAttribute("enseignant") EnseignantForm enseignant, BindingResult bindingResult,
            Model model, RedirectAttributes redirection) {
        ErreursFormulaire.verifierConfirmation(enseignant.getMotDePasseInitial(),
                enseignant.getConfirmationMotDePasse(), bindingResult);
        if (!bindingResult.hasErrors()) {
            try {
                metier.ajouterEnseignant(enseignant.versDonnees(), enseignant.getMotDePasseInitial());
                redirection.addFlashAttribute("succes", "L'enseignant a été ajouté.");
                return "redirect:/admin/enseignants";
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        enseignant.effacerMotsDePasse();
        return formulaireCreation(model);
    }

    // afficher le formulaire de modification d'un enseignant
    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model) {
        model.addAttribute("enseignant", new EnseignantForm(metier.consulterEnseignant(id)));
        return formulaireModification(id, model);
    }

    // enregistrer les modifications d'un enseignant
    @PostMapping("/{id}/modifier")
    public String enregistrer(@PathVariable("id") Long id, @Valid @ModelAttribute("enseignant") EnseignantForm enseignant,
            BindingResult bindingResult, Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                metier.modifierEnseignant(id, enseignant.versDonnees());
                redirection.addFlashAttribute("succes", "L'enseignant a été modifié.");
                return "redirect:/admin/enseignants";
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
            metier.supprimerEnseignant(id);
            redirection.addFlashAttribute("succes", "L'enseignant a été supprimé.");
        } catch (ConflitMetierException ex) {
            redirection.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/enseignants";
    }

    private String formulaireCreation(Model model) {
        model.addAttribute("mode", "creation");
        return "admin/enseignants/form";
    }

    private String formulaireModification(Long id, Model model) {
        model.addAttribute("mode", "modification");
        model.addAttribute("id", id);
        return "admin/enseignants/form";
    }
}
