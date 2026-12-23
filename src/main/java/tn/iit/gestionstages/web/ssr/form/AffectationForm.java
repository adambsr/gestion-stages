package tn.iit.gestionstages.web.ssr.form;

import jakarta.validation.constraints.NotNull;

/** Choix de l'encadrant d'un stage. */
public class AffectationForm {

    @NotNull(message = "L'encadrant est obligatoire")
    private Long enseignantId;

    public AffectationForm() {
    }

    public AffectationForm(Long enseignantId) {
        this.enseignantId = enseignantId;
    }

    public Long getEnseignantId() {
        return enseignantId;
    }

    public void setEnseignantId(Long enseignantId) {
        this.enseignantId = enseignantId;
    }
}
