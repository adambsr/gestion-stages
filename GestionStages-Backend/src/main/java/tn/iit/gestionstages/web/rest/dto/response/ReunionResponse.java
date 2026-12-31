package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record ReunionResponse(Long id, Long stageId, Long enseignantId, String auteur,
                              LocalDateTime dateHeure, String objet, String compteRendu) {
}
