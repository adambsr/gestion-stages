package tn.iit.gestionstages.web.rest.admin;

import jakarta.validation.constraints.Positive;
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
import tn.iit.gestionstages.metier.dto.EntrepriseDonnees;
import tn.iit.gestionstages.metier.dto.EntrepriseVue;

@RestController
@RequestMapping(value = "/api/admin/entreprises", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
public class EntrepriseAdminRestController {
    private final StageMetierI metier;

    public EntrepriseAdminRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping
    public List<Reponse> lister() {
        return metier.listerEntreprises().stream().map(Reponse::de).toList();
    }

    @GetMapping("/{id}")
    public Reponse consulter(@PathVariable @Positive Long id) {
        return Reponse.de(metier.consulterEntreprise(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Reponse> creer(@RequestBody Modification requete) {
        Reponse reponse = Reponse.de(metier.ajouterEntreprise(requete.donnees()));
        var uri = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                .buildAndExpand(reponse.id()).toUri();
        return ResponseEntity.created(uri).body(reponse);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Reponse modifier(@PathVariable @Positive Long id, @RequestBody Modification requete) {
        return Reponse.de(metier.modifierEntreprise(id, requete.donnees()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable @Positive Long id) {
        metier.supprimerEntreprise(id);
        return ResponseEntity.noContent().build();
    }

    public record Modification(String raisonSociale, String adresse, String email, String telephone) {
        EntrepriseDonnees donnees() {
            return new EntrepriseDonnees(raisonSociale, adresse, email, telephone);
        }
    }

    public record Reponse(Long id, String raisonSociale, String adresse, String email, String telephone) {
        static Reponse de(EntrepriseVue vue) {
            return new Reponse(vue.id(), vue.raisonSociale(), vue.adresse(), vue.email(), vue.telephone());
        }
    }
}
