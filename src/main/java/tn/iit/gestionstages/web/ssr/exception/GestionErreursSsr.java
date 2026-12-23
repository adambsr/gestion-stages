package tn.iit.gestionstages.web.ssr.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.iit.gestionstages.metier.exception.AccesInterditException;
import tn.iit.gestionstages.metier.exception.RessourceIntrouvableException;
import tn.iit.gestionstages.metier.exception.ValidationMetierException;

/**
 * Pages d'erreur des controleurs SSR uniquement ; REST garde ses reponses JSON.
 * Les refus de Spring Security ne sont pas interceptes ici.
 */
@ControllerAdvice(basePackages = "tn.iit.gestionstages.web.ssr")
public class GestionErreursSsr {

    // Hors formulaire, une donnee invalide vient de l'adresse (identifiant nul ou negatif)
    // ou d'un parametre absent ou illisible.
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class,
            ValidationMetierException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String requeteInvalide() {
        return "error/400";
    }

    @ExceptionHandler(AccesInterditException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesInterdit() {
        return "error/403";
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String ressourceIntrouvable() {
        return "error/404";
    }
}
