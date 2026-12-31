package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record DeclarationResponse(Long id, Long stageId, Long etapeId, Long etudiantId,
                                  String description, Instant dateDeclaration) {
}
