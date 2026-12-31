package tn.iit.gestionstages.web.ssr.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import tn.iit.gestionstages.metier.dto.StageDonnees;
import tn.iit.gestionstages.metier.dto.StageVue;

/** Champs du formulaire stage. L'ordre des deux dates est controle par le metier. */
public class StageForm {

    @NotNull(message = "L'étudiant est obligatoire")
    private Long etudiantId;

    @NotNull(message = "L'entreprise est obligatoire")
    private Long entrepriseId;

    @NotBlank(message = "Le sujet est obligatoire")
    @Size(min = 3, max = 200, message = "Le sujet doit contenir entre 3 et 200 caractères")
    private String sujet;

    @NotNull(message = "La date de début est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    public StageForm() {
    }

    public StageForm(StageVue stage) {
        this.etudiantId = stage.etudiantId();
        this.entrepriseId = stage.entrepriseId();
        this.sujet = stage.sujet();
        this.dateDebut = stage.dateDebut();
        this.dateFin = stage.dateFin();
    }

    public StageDonnees versDonnees() {
        return new StageDonnees(etudiantId, entrepriseId, sujet, dateDebut, dateFin);
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public void setEtudiantId(Long etudiantId) {
        this.etudiantId = etudiantId;
    }

    public Long getEntrepriseId() {
        return entrepriseId;
    }

    public void setEntrepriseId(Long entrepriseId) {
        this.entrepriseId = entrepriseId;
    }

    public String getSujet() {
        return sujet;
    }

    public void setSujet(String sujet) {
        this.sujet = sujet;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }
}
