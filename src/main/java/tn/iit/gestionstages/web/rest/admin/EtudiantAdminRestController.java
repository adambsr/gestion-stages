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
import tn.iit.gestionstages.metier.dto.EtudiantDonnees;
import tn.iit.gestionstages.metier.dto.EtudiantVue;

@RestController
@RequestMapping(value = "/api/admin/etudiants", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
public class EtudiantAdminRestController {
    private final StageMetierI metier;

    public EtudiantAdminRestController(StageMetierI metier) {
        this.metier = metier;
    }

    @GetMapping
    public List<Reponse> lister() {
        return metier.listerEtudiants().stream().map(Reponse::de).toList();
    }

    @GetMapping("/{id}")
    public Reponse consulter(@PathVariable @Positive Long id) {
        return Reponse.de(metier.consulterEtudiant(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Reponse> creer(@RequestBody Creation requete) {
        Reponse reponse = Reponse.de(metier.ajouterEtudiant(requete.donnees(), requete.motDePasseInitial()));
        var uri = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                .buildAndExpand(reponse.id()).toUri();
        return ResponseEntity.created(uri).body(reponse);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Reponse modifier(@PathVariable @Positive Long id, @RequestBody Modification requete) {
        return Reponse.de(metier.modifierEtudiant(id, requete.donnees()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable @Positive Long id) {
        metier.supprimerEtudiant(id);
        return ResponseEntity.noContent().build();
    }

    public record Creation(String matricule, String nom, String prenom, String email, String classe,
                           String motDePasseInitial) {
        EtudiantDonnees donnees() {
            return new EtudiantDonnees(matricule, nom, prenom, email, classe);
        }
    }

    public record Modification(String matricule, String nom, String prenom, String email, String classe) {
        EtudiantDonnees donnees() {
            return new EtudiantDonnees(matricule, nom, prenom, email, classe);
        }
    }

    public record Reponse(Long id, Long compteId, String matricule, String nom, String prenom, String email, String classe, boolean actif) {
        static Reponse de(EtudiantVue vue) {
            return new Reponse(vue.id(), vue.compteId(), vue.matricule(), vue.nom(), vue.prenom(), vue.email(), vue.classe(), vue.actif());
        }
    }
}
