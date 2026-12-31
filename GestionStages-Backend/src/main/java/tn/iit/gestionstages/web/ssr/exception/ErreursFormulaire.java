package tn.iit.gestionstages.web.ssr.exception;

import org.springframework.validation.BindingResult;
import tn.iit.gestionstages.metier.exception.ValidationMetierException;

/** Reporte les erreurs du metier et des mots de passe dans le BindingResult du formulaire. */
public final class ErreursFormulaire {

    private ErreursFormulaire() {
    }

    /** Un champ inconnu du formulaire (par exemple "id") devient une erreur generale. */
    public static void reporter(ValidationMetierException exception, BindingResult resultat) {
        if (exception.getChamps().isEmpty()) {
            resultat.reject("metier", exception.getMessage());
        }
        exception.getChamps().forEach((champ, message) -> {
            if (resultat.getFieldType(champ) != null) {
                resultat.rejectValue(champ, "metier", message);
            } else {
                resultat.reject("metier", message);
            }
        });
    }

    /** La longueur du mot de passe reste controlee par le metier. */
    public static void verifierConfirmation(String motDePasse, String confirmation, BindingResult resultat) {
        if (motDePasse == null || motDePasse.isBlank()) {
            resultat.rejectValue("motDePasseInitial", "obligatoire", "Le mot de passe initial est obligatoire");
        } else if (!motDePasse.equals(confirmation)) {
            resultat.rejectValue("confirmationMotDePasse", "confirmation",
                    "Les deux mots de passe ne sont pas identiques");
        }
    }
}
