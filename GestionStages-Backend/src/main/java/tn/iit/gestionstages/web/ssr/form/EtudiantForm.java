package tn.iit.gestionstages.web.ssr.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.metier.dto.EtudiantDonnees;
import tn.iit.gestionstages.metier.dto.EtudiantVue;

/** Champs du formulaire etudiant. Les deux mots de passe servent uniquement a la creation. */
public class EtudiantForm {

    @NotBlank(message = "Le matricule est obligatoire")
    @Size(max = 30, message = "Le matricule doit contenir au plus 30 caractères")
    private String matricule;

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

    @NotBlank(message = "La classe est obligatoire")
    @Size(max = 50, message = "La classe doit contenir au plus 50 caractères")
    private String classe;

    private String motDePasseInitial;
    private String confirmationMotDePasse;

    public EtudiantForm() {
    }

    public EtudiantForm(EtudiantVue etudiant) {
        this.matricule = etudiant.matricule();
        this.nom = etudiant.nom();
        this.prenom = etudiant.prenom();
        this.email = etudiant.email();
        this.classe = etudiant.classe();
    }

    public EtudiantDonnees versDonnees() {
        return new EtudiantDonnees(matricule, nom, prenom, email, classe);
    }

    public void effacerMotsDePasse() {
        motDePasseInitial = null;
        confirmationMotDePasse = null;
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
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

    public String getClasse() {
        return classe;
    }

    public void setClasse(String classe) {
        this.classe = classe;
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
