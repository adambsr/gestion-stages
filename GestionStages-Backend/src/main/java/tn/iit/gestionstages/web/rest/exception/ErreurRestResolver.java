package tn.iit.gestionstages.web.rest.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.handler.AbstractHandlerExceptionResolver;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Les échecs de routage peuvent précéder la sélection d'un contrôleur. */
@Component
class ErreurRestResolver extends AbstractHandlerExceptionResolver {
    private final ObjectMapper json;

    ErreurRestResolver(ObjectMapper json) {
        this.json = json;
        setOrder(Ordered.HIGHEST_PRECEDENCE);
    }

    @Override
    protected ModelAndView doResolveException(HttpServletRequest requete, HttpServletResponse reponse,
            Object controleur, Exception exception) {
        String chemin = requete.getRequestURI().substring(requete.getContextPath().length());
        if (!chemin.startsWith("/api/") || reponse.isCommitted()) {
            return null;
        }
        ErreurRest erreur;
        if (exception instanceof HttpRequestMethodNotSupportedException methode) {
            erreur = ErreurRest.METHODE_INTERDITE;
            methode.getHeaders().forEach((nom, valeurs) -> valeurs.forEach(valeur -> reponse.addHeader(nom, valeur)));
        } else if (exception instanceof HttpMediaTypeNotSupportedException format) {
            erreur = ErreurRest.FORMAT_INVALIDE;
            format.getHeaders().forEach((nom, valeurs) -> valeurs.forEach(valeur -> reponse.addHeader(nom, valeur)));
        } else if (exception instanceof NoResourceFoundException) {
            erreur = ErreurRest.INTROUVABLE;
        } else {
            return null;
        }
        try {
            String corps = json.writeValueAsString(erreur.corps(null, Map.of()));
            reponse.setStatus(erreur.statut());
            reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
            reponse.getWriter().write(corps);
            return new ModelAndView();
        } catch (IOException e) {
            return null;
        }
    }
}
