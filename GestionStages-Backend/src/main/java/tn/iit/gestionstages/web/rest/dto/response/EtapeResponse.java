package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import tn.iit.gestionstages.metier.enums.EtatEtape;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record EtapeResponse(Long id, Long stageId, int ordre, String libelle, EtatEtape etat,
                             Long derniereDeclarationId, Long declarationValideeId,
                             Long validateurId, Instant dateValidation) {
}
