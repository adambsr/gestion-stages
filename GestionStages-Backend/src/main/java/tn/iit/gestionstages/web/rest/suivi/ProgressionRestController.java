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
import tn.iit.gestionstages.web.rest.dto.request.AvancementRequest;
import tn.iit.gestionstages.web.rest.dto.request.ValidationRequest;
import tn.iit.gestionstages.web.rest.dto.response.DeclarationResponse;
import tn.iit.gestionstages.web.rest.dto.response.EtapeResponse;
import tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest;

import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versDonnees;
import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versReponse;

@RestController
@RequestMapping("/api/stages/{stageId}/etapes")
public class ProgressionRestController {
    private final StageMetierI metier;

    public ProgressionRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<EtapeResponse> lister(@PathVariable @Positive Long stageId) {
        return metier.listerEtapes(stageId).stream().map(MapperSuiviRest::versReponse).toList();
    }

    @GetMapping(value = "/{etapeId}/avancements", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<DeclarationResponse> declarations(@PathVariable @Positive Long stageId,
                                                 @PathVariable @Positive Long etapeId) {
        return metier.listerDeclarations(stageId, etapeId).stream().map(MapperSuiviRest::versReponse).toList();
    }

    @PostMapping(value = "/{etapeId}/avancements",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DeclarationResponse declarer(@PathVariable @Positive Long stageId, @PathVariable @Positive Long etapeId,
                                       @Valid @NotNull(message = "Le corps JSON est obligatoire.")
                                       @RequestBody(required = false) AvancementRequest requete) {
        return versReponse(metier.declarerAvancement(stageId, etapeId, versDonnees(requete)));
    }

    @PostMapping(value = "/{etapeId}/validation",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public EtapeResponse valider(@PathVariable @Positive Long stageId, @PathVariable @Positive Long etapeId,
                                @Valid @NotNull(message = "Le corps JSON est obligatoire.")
                                @RequestBody(required = false) ValidationRequest requete) {
        return versReponse(metier.validerEtape(stageId, etapeId, requete.declarationId()));
    }
}
