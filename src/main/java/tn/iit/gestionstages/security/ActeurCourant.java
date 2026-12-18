package tn.iit.gestionstages.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tn.iit.gestionstages.metier.exception.AccesInterditException;
import tn.iit.gestionstages.model.Compte;
import tn.iit.gestionstages.repository.CompteRepository;

@Component
public class ActeurCourant {

    private final CompteRepository comptes;

    public ActeurCourant(CompteRepository comptes) {
        this.comptes = comptes;
    }

    public Compte compte() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || !(authentication.getPrincipal() instanceof ComptePrincipal principal)
                || principal.getCompteId() == null) {
            throw new AccesInterditException("Une identité authentifiée est nécessaire.");
        }
        Compte compte = comptes.findById(principal.getCompteId())
                .orElseThrow(() -> new AccesInterditException("Le compte n'est plus disponible."));
        if (!compte.isActif()) {
            throw new AccesInterditException("Le compte est désactivé.");
        }
        return compte;
    }
}
