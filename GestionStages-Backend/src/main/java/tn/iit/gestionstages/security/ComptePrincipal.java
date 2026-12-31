package tn.iit.gestionstages.security;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import tn.iit.gestionstages.model.Compte;

/** Principal produit cote serveur. Le role metier sera toujours relu en base. */
public final class ComptePrincipal extends User {

    private static final long serialVersionUID = 1L;
    private final Long compteId;

    public ComptePrincipal(Compte compte) {
        super(compte.getEmail(), compte.getMotDePasseHash(), compte.isActif(), true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + compte.getRole().name())));
        this.compteId = compte.getId();
    }

    public Long getCompteId() {
        return compteId;
    }
}
