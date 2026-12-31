package tn.iit.gestionstages.web.rest.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.gestionstages.metier.StageMetierI;

@RestController
@RequestMapping(value = "/api/admin", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
public class AdministrationRestController {
    private final StageMetierI metier;

    public AdministrationRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping("/compte")
    public CompteConnecte compte() {
        return new CompteConnecte(metier.consulterMonCompte().email());
    }

    @PutMapping(value = "/comptes/{id}/activation", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> activation(@PathVariable @Positive Long id, @Valid @RequestBody Activation requete) {
        metier.definirActivationCompte(id, requete.actif());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/statistiques")
    public Statistiques statistiques() {
        var vue = metier.consulterStatistiques();
        return new Statistiques(vue.total(), vue.planifies(), vue.enCours(), vue.termines(),
                vue.affectes(), vue.sansEncadrant());
    }

    public record Activation(@NotNull Boolean actif) {}

    public record CompteConnecte(String email) {}

    public record Statistiques(long total, long planifies, long enCours, long termines, long affectes,
                               long sansEncadrant) {}
}
