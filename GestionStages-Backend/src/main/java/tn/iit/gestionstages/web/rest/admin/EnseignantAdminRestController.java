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
import tn.iit.gestionstages.metier.dto.EnseignantDonnees;
import tn.iit.gestionstages.metier.dto.EnseignantVue;

@RestController
@RequestMapping(value = "/api/admin/enseignants", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
public class EnseignantAdminRestController {
    private final StageMetierI metier;

    public EnseignantAdminRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping
    public List<Reponse> lister() {
        return metier.listerEnseignants().stream().map(Reponse::de).toList();
    }

    @GetMapping("/{id}")
    public Reponse consulter(@PathVariable @Positive Long id) {
        return Reponse.de(metier.consulterEnseignant(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Reponse> creer(@RequestBody Creation requete) {
        Reponse reponse = Reponse.de(metier.ajouterEnseignant(requete.donnees(), requete.motDePasseInitial()));
        var uri = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                .buildAndExpand(reponse.id()).toUri();
        return ResponseEntity.created(uri).body(reponse);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Reponse modifier(@PathVariable @Positive Long id, @RequestBody Modification requete) {
        return Reponse.de(metier.modifierEnseignant(id, requete.donnees()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable @Positive Long id) {
        metier.supprimerEnseignant(id);
        return ResponseEntity.noContent().build();
    }

    public record Creation(String nom, String prenom, String email, String specialite,
                           String motDePasseInitial) {
        EnseignantDonnees donnees() {
            return new EnseignantDonnees(nom, prenom, email, specialite);
        }
    }

    public record Modification(String nom, String prenom, String email, String specialite) {
        EnseignantDonnees donnees() {
            return new EnseignantDonnees(nom, prenom, email, specialite);
        }
    }

    public record Reponse(Long id, Long compteId, String nom, String prenom, String email, String specialite, boolean actif) {
        static Reponse de(EnseignantVue vue) {
            return new Reponse(vue.id(), vue.compteId(), vue.nom(), vue.prenom(), vue.email(), vue.specialite(), vue.actif());
        }
    }
}
