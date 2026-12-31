package tn.iit.gestionstages.web.rest.exception;

import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import tn.iit.gestionstages.web.rest.dto.response.ErreurRestResponse;

enum ErreurRest {
    VALIDATION(HttpStatus.BAD_REQUEST, "Certaines données sont invalides."),
    ACCES_INTERDIT(HttpStatus.FORBIDDEN, "Accès interdit."),
    INTROUVABLE(HttpStatus.NOT_FOUND, "Ressource introuvable."),
    METHODE_INTERDITE(HttpStatus.METHOD_NOT_ALLOWED, "Méthode HTTP non autorisée."),
    CONFLIT(HttpStatus.CONFLICT, "L'opération est en conflit avec l'état actuel de la ressource."),
    FORMAT_INVALIDE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de contenu non pris en charge."),
    ERREUR_INTERNE(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.");

    private final HttpStatus statut;
    private final String message;

    ErreurRest(HttpStatus statut, String message) {
        this.statut = statut;
        this.message = message;
    }

    int statut() {
        return statut.value();
    }

    ErreurRestResponse corps(String detail, Map<String, String> champs) {
        return new ErreurRestResponse(statut(), name(), detail == null ? message : detail, champs);
    }

    ResponseEntity<ErreurRestResponse> reponse(String detail, Map<String, String> champs) {
        return ResponseEntity.status(statut).cacheControl(CacheControl.noStore()).body(corps(detail, champs));
    }
}
