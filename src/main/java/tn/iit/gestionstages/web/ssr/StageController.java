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
import tn.iit.gestionstages.metier.dto.StageVue;
import tn.iit.gestionstages.metier.enums.EtatStage;
import tn.iit.gestionstages.metier.exception.ConflitMetierException;
import tn.iit.gestionstages.metier.exception.ValidationMetierException;
import tn.iit.gestionstages.web.ssr.exception.ErreursFormulaire;
import tn.iit.gestionstages.web.ssr.form.AffectationForm;
import tn.iit.gestionstages.web.ssr.form.StageForm;

/** Pages d'administration des stages. */
@Controller
@RequestMapping("/admin/stages")
public class StageController {

    private final StageMetierI metier;

    public StageController(StageMetierI metier) {
        this.metier = metier;
    }

    // seuls ces champs du formulaire sont lus ; l'etat et l'encadrant n'en font pas partie
    @InitBinder("stage")
    public void limiterChamps(WebDataBinder binder) {
        binder.setAllowedFields("etudiantId", "entrepriseId", "sujet", "dateDebut", "dateFin");
    }

    @InitBinder("affectation")
    public void limiterChampsAffectation(WebDataBinder binder) {
        binder.setAllowedFields("enseignantId");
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

    // afficher le formulaire de saisie d'un nouveau stage
    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("stage", new StageForm());
        return formulaireCreation(model);
    }

    // enregistrer un nouveau stage, puis afficher son detail
    @PostMapping
    public String ajouter(@Valid @ModelAttribute("stage") StageForm stage, BindingResult bindingResult,
            Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                Long id = metier.creerStage(stage.versDonnees()).id();
                redirection.addFlashAttribute("succes", "Le stage a été ajouté.");
                return "redirect:/admin/stages/" + id;
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        return formulaireCreation(model);
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        model.addAttribute("stage", metier.consulterStage(id));
        model.addAttribute("etat", metier.getEtat(id));
        model.addAttribute("historique", metier.consulterHistorique(id));
        return "admin/stages/detail";
    }

    // afficher le formulaire de modification ; un stage termine reste en lecture seule
    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Model model, RedirectAttributes redirection) {
        StageVue actuel = metier.consulterStage(id);
        if (actuel.etat() == EtatStage.TERMINE) {
            redirection.addFlashAttribute("erreur", "Le stage terminé est en lecture seule.");
            return "redirect:/admin/stages/" + id;
        }
        model.addAttribute("stage", new StageForm(actuel));
        return formulaireModification(id, model);
    }

    // enregistrer les modifications d'un stage
    @PostMapping("/{id}/modifier")
    public String enregistrer(@PathVariable("id") Long id, @Valid @ModelAttribute("stage") StageForm stage,
            BindingResult bindingResult, Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                metier.modifierStage(id, stage.versDonnees());
                redirection.addFlashAttribute("succes", "Le stage a été modifié.");
                return "redirect:/admin/stages/" + id;
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        return formulaireModification(id, model);
    }

    // retour a la liste apres suppression, au detail en cas de refus
    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, RedirectAttributes redirection) {
        try {
            metier.supprimerStage(id);
            redirection.addFlashAttribute("succes", "Le stage a été supprimé.");
            return "redirect:/admin/stages";
        } catch (ConflitMetierException ex) {
            redirection.addFlashAttribute("erreur", ex.getMessage());
            return "redirect:/admin/stages/" + id;
        }
    }

    // choisir l'encadrant, l'encadrant actuel est preselectionne
    @GetMapping("/{id}/affectation")
    public String affectation(@PathVariable("id") Long id, Model model, RedirectAttributes redirection) {
        StageVue stage = metier.consulterStage(id);
        if (stage.etat() == EtatStage.TERMINE) {
            redirection.addFlashAttribute("erreur", "Le stage terminé est en lecture seule.");
            return "redirect:/admin/stages/" + id;
        }
        model.addAttribute("affectation", new AffectationForm(stage.enseignantId()));
        return formulaireAffectation(id, model);
    }

    // enregistrer l'encadrant, pour une premiere affectation comme pour un changement
    @PostMapping("/{id}/affectation")
    public String affecter(@PathVariable("id") Long id,
            @Valid @ModelAttribute("affectation") AffectationForm affectation, BindingResult bindingResult,
            Model model, RedirectAttributes redirection) {
        if (!bindingResult.hasErrors()) {
            try {
                metier.affecterEncadrant(id, affectation.getEnseignantId());
                redirection.addFlashAttribute("succes", "L'encadrant a été affecté.");
                return "redirect:/admin/stages/" + id;
            } catch (ValidationMetierException ex) {
                ErreursFormulaire.reporter(ex, bindingResult);
            } catch (ConflitMetierException ex) {
                model.addAttribute("erreur", ex.getMessage());
            }
        }
        return formulaireAffectation(id, model);
    }

    @PostMapping("/{id}/demarrer")
    public String demarrer(@PathVariable("id") Long id, RedirectAttributes redirection) {
        try {
            metier.demarrerStage(id);
            redirection.addFlashAttribute("succes", "Le stage a démarré.");
        } catch (ConflitMetierException ex) {
            redirection.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/stages/" + id;
    }

    // l'etat vient du metier, il n'est pas recalcule ici
    @GetMapping("/{id}/etat")
    public String etat(@PathVariable("id") Long id, Model model) {
        model.addAttribute("stageId", id);
        model.addAttribute("etat", metier.getEtat(id));
        return "admin/stages/etat";
    }

    @GetMapping("/{id}/historique")
    public String historique(@PathVariable("id") Long id, Model model) {
        model.addAttribute("stage", metier.consulterStage(id));
        model.addAttribute("historique", metier.consulterHistorique(id));
        return "admin/stages/historique";
    }

    private String formulaireAffectation(Long id, Model model) {
        model.addAttribute("stage", metier.consulterStage(id));
        model.addAttribute("enseignants", metier.listerEnseignants());
        return "admin/stages/affectation";
    }

    private String formulaireCreation(Model model) {
        model.addAttribute("mode", "creation");
        return formulaire(model);
    }

    // actuel : stage enregistre, pour afficher l'etudiant en lecture seule une fois le stage demarre
    private String formulaireModification(Long id, Model model) {
        model.addAttribute("actuel", metier.consulterStage(id));
        model.addAttribute("mode", "modification");
        model.addAttribute("id", id);
        return formulaire(model);
    }

    // les listes de selection sont rechargees a chaque affichage du formulaire
    private String formulaire(Model model) {
        model.addAttribute("etudiants", metier.listerEtudiants());
        model.addAttribute("entreprises", metier.listerEntreprises());
        return "admin/stages/form";
    }
}
