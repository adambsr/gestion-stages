package tn.iit.gestionstages.web.rest.suivi;

import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.StageVue;
import tn.iit.gestionstages.web.rest.dto.response.EtatResponse;
import tn.iit.gestionstages.web.rest.dto.response.HistoriqueResponse;
import tn.iit.gestionstages.web.rest.dto.response.StageResponse;
import tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest;

import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versReponse;

@RestController
@RequestMapping("/api/stages")
public class StageRestController {
    private final StageMetierI metier;

    public StageRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<StageResponse> lister(Authentication authentification) {
        boolean enseignant = authentification.getAuthorities().stream()
                .anyMatch(autorite -> "ROLE_ENSEIGNANT".equals(autorite.getAuthority()));
        List<StageVue> stages = enseignant ? metier.listerStagesEncadres() : metier.listerMesStages();
        return stages.stream().map(MapperSuiviRest::versReponse).toList();
    }

    @GetMapping(value = "/{stageId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public StageResponse consulter(@PathVariable @Positive Long stageId) {
        return versReponse(metier.consulterStage(stageId));
    }

    @GetMapping(value = "/{stageId}/etat", produces = MediaType.APPLICATION_JSON_VALUE)
    public EtatResponse etat(@PathVariable @Positive Long stageId) {
        return new EtatResponse(stageId, metier.getEtat(stageId));
    }

    @GetMapping(value = "/{stageId}/historique", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<HistoriqueResponse> historique(@PathVariable @Positive Long stageId) {
        return metier.consulterHistorique(stageId).stream().map(MapperSuiviRest::versReponse).toList();
    }
}
