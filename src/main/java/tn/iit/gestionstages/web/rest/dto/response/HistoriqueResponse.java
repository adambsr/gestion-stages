package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import tn.iit.gestionstages.metier.enums.EtatStage;
import tn.iit.gestionstages.metier.enums.EvenementStage;
import tn.iit.gestionstages.metier.enums.Role;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record HistoriqueResponse(Long id, Long stageId, EvenementStage evenement, String auteur,
                                 Role roleAuteur, Instant dateEvenement, String detail,
                                 EtatStage ancienEtat, EtatStage nouvelEtat) {
}
