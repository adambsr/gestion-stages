package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import tn.iit.gestionstages.metier.enums.TypeObservation;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record ObservationResponse(Long id, Long stageId, Long enseignantId, String auteur,
                                   TypeObservation type, String contenu, Instant dateCreation) {
}
