package tn.iit.gestionstages.web.ssr.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.gestionstages.metier.dto.EntrepriseDonnees;
import tn.iit.gestionstages.metier.dto.EntrepriseVue;

/** Champs du formulaire entreprise. Seule la raison sociale est obligatoire. */
public class EntrepriseForm {

    @NotBlank(message = "La raison sociale est obligatoire")
    @Size(max = 150, message = "La raison sociale doit contenir au plus 150 caractères")
    private String raisonSociale;

    @Size(max = 250, message = "L'adresse doit contenir au plus 250 caractères")
    private String adresse;

    @Email(message = "L'e-mail n'est pas valide")
    @Size(max = 150, message = "L'e-mail doit contenir au plus 150 caractères")
    private String email;

    @Size(max = 30, message = "Le téléphone doit contenir au plus 30 caractères")
    private String telephone;

    public EntrepriseForm() {
    }

    public EntrepriseForm(EntrepriseVue entreprise) {
        this.raisonSociale = entreprise.raisonSociale();
        this.adresse = entreprise.adresse();
        this.email = entreprise.email();
        this.telephone = entreprise.telephone();
    }

    public EntrepriseDonnees versDonnees() {
        return new EntrepriseDonnees(raisonSociale, adresse, email, telephone);
    }

    public String getRaisonSociale() {
        return raisonSociale;
    }

    public void setRaisonSociale(String raisonSociale) {
        this.raisonSociale = raisonSociale;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }
}
