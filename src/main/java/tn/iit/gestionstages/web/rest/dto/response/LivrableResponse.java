package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record LivrableResponse(Long id, Long stageId, Long etudiantId, String titre,
                               String description, String lien, Instant dateDepot) {
}
