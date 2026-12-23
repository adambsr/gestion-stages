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
import tn.iit.gestionstages.web.ssr.form.EtudiantForm;

/** Gestion des etudiants par l'administrateur. */
@Controller
@RequestMapping("/admin/etudiants")
public class EtudiantController {

    private final StageMetierI metier;

    public EtudiantController(StageMetierI metier) {
        this.metier = metier;
    }

    // seuls ces champs sont lus ; les mots de passe sont ignores en modification
    @InitBinder("etudiant")
    public void limiterChamps(WebDataBinder binder, @PathVariable(name = "id", required = false) Long id) {
        if (id == null) {
            binder.setAllowedFields("matricule", "nom", "prenom", "email", "classe",
                    "motDePasseInitial", "confirmationMotDePasse");
        } else {
            binder.setAllowedFields("matricule", "nom", "prenom", "email", "classe");
        }
    }

    // rubrique active dans la barre de navigation
    @ModelAttribute("rubrique")
    public String rubrique() {
        return "etudiants";
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("etudiants", metier.listerEtudiants());
        return "admin/etudiants/liste";
    }

    // afficher le formulaire de saisie d'un nouvel etudiant
    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("etudiant", new EtudiantForm());
        return formulaireCreation(model);
    }

    // enregistrer un nouvel etudiant et son compte
    @PostMapping
    public String ajouter(@Valid @ModelAttribute("etudiant") EtudiantForm etudiant, BindingResult bindingResult,
            Model model, RedirectAttributes redirection) {
        ErreursFormulaire.verifierConfirmation(etudiant.getMotDePasseInitial(),
                etudiant.getConfirmationMotDePasse(), bindingResult);
        if (!bindingResult.hasErrors()) {
            try {
                metier.ajouterEtudiant(etudiant.versDonnees(), etudiant.getMotDePasseInitial());
                redirection.addFlashAttribute("succes", "L'étudiant a été ajouté.");
                return "redirect:/admin/etudiants";
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        etudiant.effacerMotsDePasse();
        return formulaireCreation(model);
    }

    // afficher le formulaire de modification d'un etudiant
    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model) {
        model.addAttribute("etudiant", new EtudiantForm(metier.consulterEtudiant(id)));
        return formulaireModification(id, model);
    }

    // enregistrer les modifications d'un etudiant
    @PostMapping("/{id}/modifier")
    public String enregistrer(@PathVariable("id") Long id, @Valid @ModelAttribute("etudiant") EtudiantForm etudiant,
            BindingResult bindingResult, Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                metier.modifierEtudiant(id, etudiant.versDonnees());
                redirection.addFlashAttribute("succes", "L'étudiant a été modifié.");
                return "redirect:/admin/etudiants";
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
            metier.supprimerEtudiant(id);
            redirection.addFlashAttribute("succes", "L'étudiant a été supprimé.");
        } catch (ConflitMetierException ex) {
            redirection.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/etudiants";
    }

    private String formulaireCreation(Model model) {
        model.addAttribute("mode", "creation");
        return "admin/etudiants/form";
    }

    private String formulaireModification(Long id, Model model) {
        model.addAttribute("mode", "modification");
        model.addAttribute("id", id);
        return "admin/etudiants/form";
    }
}
