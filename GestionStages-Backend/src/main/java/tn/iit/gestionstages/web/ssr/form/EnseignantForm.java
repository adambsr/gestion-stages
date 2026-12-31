package tn.iit.gestionstages.web.ssr.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.metier.dto.EnseignantDonnees;
import tn.iit.gestionstages.metier.dto.EnseignantVue;

/** Champs du formulaire enseignant. Les deux mots de passe servent uniquement a la creation. */
public class EnseignantForm {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 80, message = "Le nom doit contenir au plus 80 caractères")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 80, message = "Le prénom doit contenir au plus 80 caractères")
    private String prenom;

    @NotBlank(message = "L'e-mail est obligatoire")
    @Email(message = "L'e-mail n'est pas valide")
    @Size(max = 150, message = "L'e-mail doit contenir au plus 150 caractères")
    private String email;

    @NotBlank(message = "La spécialité est obligatoire")
    @Size(max = 100, message = "La spécialité doit contenir au plus 100 caractères")
    private String specialite;

    private String motDePasseInitial;
    private String confirmationMotDePasse;

    public EnseignantForm() {
    }

    public EnseignantForm(EnseignantVue enseignant) {
        this.nom = enseignant.nom();
        this.prenom = enseignant.prenom();
        this.email = enseignant.email();
        this.specialite = enseignant.specialite();
    }

    public EnseignantDonnees versDonnees() {
        return new EnseignantDonnees(nom, prenom, email, specialite);
    }

    public void effacerMotsDePasse() {
        motDePasseInitial = null;
        confirmationMotDePasse = null;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public String getMotDePasseInitial() {
        return motDePasseInitial;
    }

    public void setMotDePasseInitial(String motDePasseInitial) {
        this.motDePasseInitial = motDePasseInitial;
    }

    public String getConfirmationMotDePasse() {
        return confirmationMotDePasse;
    }

    public void setConfirmationMotDePasse(String confirmationMotDePasse) {
        this.confirmationMotDePasse = confirmationMotDePasse;
    }
}
