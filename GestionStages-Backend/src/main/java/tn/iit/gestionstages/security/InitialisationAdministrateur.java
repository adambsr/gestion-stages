package tn.iit.gestionstages.security;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import jakarta.validation.Validator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.model.Compte;
import tn.iit.gestionstages.repository.CompteRepository;

@Component
@Order(0)
@ConditionalOnProperty(prefix = "gestion-stages.admin", name = "initialisation-active",
        havingValue = "true", matchIfMissing = true)
public class InitialisationAdministrateur implements ApplicationRunner {

    private final CompteRepository comptes;
    private final PasswordEncoder encoder;
    private final Validator validator;
    private final Environment environment;

    public InitialisationAdministrateur(CompteRepository comptes, PasswordEncoder encoder,
            Validator validator, Environment environment) {
        this.comptes = comptes;
        this.encoder = encoder;
        this.validator = validator;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (comptes.existsByRole(Role.ADMIN)) {
            return;
        }
        String email = environment.getProperty("ADMIN_EMAIL");
        String motDePasse = environment.getProperty("ADMIN_PASSWORD");
        if (motDePasse == null || motDePasse.isBlank() || motDePasse.length() < 8
                || motDePasse.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw configurationInvalide();
        }
        Compte compte = new Compte();
        compte.setEmail(email == null ? null : email.strip().toLowerCase(Locale.ROOT));
        compte.setMotDePasseHash(encoder.encode(motDePasse));
        compte.setRole(Role.ADMIN);
        compte.setActif(true);
        if (!validator.validate(compte).isEmpty() || comptes.existsByEmailIgnoreCase(compte.getEmail())) {
            throw configurationInvalide();
        }
        try {
            comptes.saveAndFlush(compte);
        } catch (DataIntegrityViolationException ex) {
            throw configurationInvalide();
        }
    }

    private IllegalStateException configurationInvalide() {
        return new IllegalStateException(
                "Initialisation administrateur impossible. Vérifier ADMIN_EMAIL, ADMIN_PASSWORD et l'unicité du compte.");
    }
}
