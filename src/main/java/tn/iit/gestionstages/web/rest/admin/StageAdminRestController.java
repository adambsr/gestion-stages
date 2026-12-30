package tn.iit.gestionstages.web.rest.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.StageDonnees;
import tn.iit.gestionstages.web.rest.dto.response.EtatResponse;
import tn.iit.gestionstages.web.rest.dto.response.HistoriqueResponse;
import tn.iit.gestionstages.web.rest.dto.response.StageResponse;
import tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest;

import static tn.iit.gestionstages.web.rest.mapper.MapperSuiviRest.versReponse;

@RestController
@RequestMapping(value = "/api/admin/stages", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
public class StageAdminRestController {
    private final StageMetierI metier;

    public StageAdminRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping
    public List<StageResponse> lister() {
        return metier.listerStages().stream().map(MapperSuiviRest::versReponse).toList();
    }

    @GetMapping("/{id}")
    public StageResponse consulter(@PathVariable @Positive Long id) {
        return versReponse(metier.consulterStage(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StageResponse> creer(@RequestBody Requete requete) {
        var reponse = versReponse(metier.creerStage(requete.donnees()));
        var uri = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                .buildAndExpand(reponse.id()).toUri();
        return ResponseEntity.created(uri).body(reponse);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public StageResponse modifier(@PathVariable @Positive Long id, @RequestBody Requete requete) {
        return versReponse(metier.modifierStage(id, requete.donnees()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable @Positive Long id) {
        metier.supprimerStage(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(value = "/{id}/affectation", consumes = MediaType.APPLICATION_JSON_VALUE)
    public StageResponse affecter(@PathVariable @Positive Long id, @Valid @RequestBody Affectation requete) {
        return versReponse(metier.affecterEncadrant(id, requete.enseignantId()));
    }

    @PostMapping("/{id}/demarrage")
    public StageResponse demarrer(@PathVariable @Positive Long id) {
        return versReponse(metier.demarrerStage(id));
    }

    @GetMapping("/{id}/etat")
    public EtatResponse etat(@PathVariable @Positive Long id) {
        return new EtatResponse(id, metier.getEtat(id));
    }

    @GetMapping("/{id}/historique")
    public List<HistoriqueResponse> historique(@PathVariable @Positive Long id) {
        return metier.consulterHistorique(id).stream().map(MapperSuiviRest::versReponse).toList();
    }

    public record Requete(Long etudiantId, Long entrepriseId, String sujet, LocalDate dateDebut, LocalDate dateFin) {
        StageDonnees donnees() {
            return new StageDonnees(etudiantId, entrepriseId, sujet, dateDebut, dateFin);
        }
    }

    public record Affectation(@NotNull @Positive Long enseignantId) {}
}
