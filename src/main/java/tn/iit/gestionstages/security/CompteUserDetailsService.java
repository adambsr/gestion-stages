package tn.iit.gestionstages.security;

import java.util.Locale;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.gestionstages.model.Compte;
import tn.iit.gestionstages.repository.CompteRepository;

@Service
@Transactional(readOnly = true)
public class CompteUserDetailsService implements UserDetailsService {

    private final CompteRepository comptes;

    public CompteUserDetailsService(CompteRepository comptes) {
        this.comptes = comptes;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        String email = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        return comptes.findByEmailIgnoreCase(email).map(ComptePrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Identifiants invalides."));
    }

    public Optional<ComptePrincipal> chargerActif(Long id) {
        return comptes.findById(id).filter(Compte::isActif).map(compte -> {
            ComptePrincipal principal = new ComptePrincipal(compte);
            principal.eraseCredentials();
            return principal;
        });
    }
}
