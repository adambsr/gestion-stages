package tn.iit.gestionstages.web.rest.suivi;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.web.rest.dto.request.ObservationRequest;
import tn.iit.gestionstages.web.rest.dto.response.ObservationResponse;
import tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest;

import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versDonnees;
import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versReponse;

@RestController
@RequestMapping("/api/stages/{stageId}/observations")
public class ObservationRestController {
    private final StageMetierI metier;

    public ObservationRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ObservationResponse> lister(@PathVariable @Positive Long stageId) {
        return metier.listerObservations(stageId).stream().map(MapperSuiviRest::versReponse).toList();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationResponse ajouter(@PathVariable @Positive Long stageId,
                                      @Valid @NotNull(message = "Le corps JSON est obligatoire.")
                                      @RequestBody(required = false) ObservationRequest requete) {
        return versReponse(metier.ajouterObservation(stageId, versDonnees(requete)));
    }
}
