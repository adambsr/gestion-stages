package tn.iit.gestionstages.web.rest.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.iit.gestionstages.metier.exception.AccesInterditException;
import tn.iit.gestionstages.metier.exception.ConflitMetierException;
import tn.iit.gestionstages.metier.exception.RessourceIntrouvableException;
import tn.iit.gestionstages.metier.exception.ValidationMetierException;
import tn.iit.gestionstages.web.rest.dto.response.ErreurRestResponse;

@RestControllerAdvice(basePackages = "tn.iit.gestionstages.web.rest")
class GestionErreursRest {
    private static final Logger JOURNAL = LoggerFactory.getLogger(GestionErreursRest.class);

    @ExceptionHandler(ValidationMetierException.class)
    ResponseEntity<ErreurRestResponse> validationMetier(ValidationMetierException exception) {
        return ErreurRest.VALIDATION.reponse(exception.getMessage(), exception.getChamps());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErreurRestResponse> formulaireInvalide(MethodArgumentNotValidException exception) {
        Map<String, String> champs = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(erreur ->
                champs.putIfAbsent(erreur.getField(), erreur.getDefaultMessage()));
        return ErreurRest.VALIDATION.reponse(null, champs);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ErreurRestResponse> parametresInvalides(HandlerMethodValidationException exception) {
        Map<String, String> champs = new LinkedHashMap<>();
        exception.getAllValidationResults().forEach(resultat -> {
            if (resultat instanceof ParameterErrors erreurs) {
                erreurs.getFieldErrors().forEach(erreur ->
                        champs.putIfAbsent(erreur.getField(), erreur.getDefaultMessage()));
            } else {
                String nom = resultat.getMethodParameter().getParameterName();
                if (nom != null) {
                    resultat.getResolvableErrors().forEach(erreur ->
                            champs.putIfAbsent(nom, erreur.getDefaultMessage()));
                }
            }
        });
        return ErreurRest.VALIDATION.reponse(null, champs);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErreurRestResponse> identifiantInvalide(MethodArgumentTypeMismatchException exception) {
        return ErreurRest.VALIDATION.reponse(null, Map.of(exception.getName(), "Identifiant positif requis."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErreurRestResponse> corpsInvalide(HttpMessageNotReadableException exception) {
        if (exception.getCause() instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            String champ = mapping.getPath().get(0).getFieldName();
            if (champ != null) {
                return ErreurRest.VALIDATION.reponse(null, Map.of(champ, "Champ JSON inconnu ou invalide."));
            }
        }
        return ErreurRest.VALIDATION.reponse("Le corps JSON est absent ou invalide.", Map.of());
    }

    @ExceptionHandler(AccesInterditException.class)
    ResponseEntity<ErreurRestResponse> accesInterdit() {
        return ErreurRest.ACCES_INTERDIT.reponse(null, Map.of());
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    ResponseEntity<ErreurRestResponse> introuvable() {
        return ErreurRest.INTROUVABLE.reponse(null, Map.of());
    }

    @ExceptionHandler(ConflitMetierException.class)
    ResponseEntity<ErreurRestResponse> conflit(ConflitMetierException exception) {
        return ErreurRest.CONFLIT.reponse(exception.getMessage(), Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErreurRestResponse> erreurInterne(Exception exception) throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException
                || exception instanceof ErrorResponse) {
            throw exception;
        }
        JOURNAL.error("Erreur interne REST ({})", exception.getClass().getSimpleName());
        return ErreurRest.ERREUR_INTERNE.reponse(null, Map.of());
    }
}
