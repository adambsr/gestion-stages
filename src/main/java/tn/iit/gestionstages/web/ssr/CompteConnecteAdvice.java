package tn.iit.gestionstages.web.ssr;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.CompteVue;

/**
 * Compte affiche par le layout. Limite aux controleurs d'administration :
 * la page de connexion est publique et n'a pas de compte courant.
 */
@ControllerAdvice(assignableTypes = {StageController.class, EtudiantController.class,
        EnseignantController.class, EntrepriseController.class, StatistiqueController.class})
public class CompteConnecteAdvice {

    private final StageMetierI metier;

    public CompteConnecteAdvice(StageMetierI metier) {
        this.metier = metier;
    }

    @ModelAttribute("compteConnecte")
    public CompteVue compteConnecte() {
        return metier.consulterMonCompte();
    }
}
