package tn.iit.gestionstages.web.rest.suivi;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.web.rest.dto.request.ReunionRequest;
import tn.iit.gestionstages.web.rest.dto.response.ReunionResponse;
import tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest;

import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versDonnees;
import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versReponse;

@RestController
@RequestMapping("/api/stages/{stageId}/reunions")
public class ReunionRestController {
    private final StageMetierI metier;

    public ReunionRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ReunionResponse> lister(@PathVariable @Positive Long stageId) {
        return metier.listerReunions(stageId).stream().map(MapperSuiviRest::versReponse).toList();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReunionResponse ajouter(@PathVariable @Positive Long stageId,
                                  @Valid @NotNull(message = "Le corps JSON est obligatoire.")
                                  @RequestBody(required = false) ReunionRequest requete) {
        return versReponse(metier.ajouterReunion(stageId, versDonnees(requete)));
    }

    @PutMapping(value = "/{reunionId}",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ReunionResponse modifier(@PathVariable @Positive Long stageId, @PathVariable @Positive Long reunionId,
                                   @Valid @NotNull(message = "Le corps JSON est obligatoire.")
                                   @RequestBody(required = false) ReunionRequest requete) {
        return versReponse(metier.modifierReunion(stageId, reunionId, versDonnees(requete)));
    }

    @DeleteMapping("/{reunionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable @Positive Long stageId, @PathVariable @Positive Long reunionId) {
        metier.supprimerReunion(stageId, reunionId);
    }
}
