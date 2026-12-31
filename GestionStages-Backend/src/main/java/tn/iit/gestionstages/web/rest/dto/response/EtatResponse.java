package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.iit.gestionstages.metier.enums.EtatStage;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record EtatResponse(Long stageId, EtatStage etat) {
}
