package tn.iit.gestionstages.web.rest.dto.response;

import java.util.Map;

public record ErreurRestResponse(int status, String code, String message, Map<String, String> champs) {
}
