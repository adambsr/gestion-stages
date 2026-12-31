package tn.iit.gestionstages.security;

import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.model.Compte;
import tn.iit.gestionstages.repository.CompteRepository;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:initialisation;DB_CLOSE_DELAY=-1",
        "gestion-stages.admin.initialisation-active=true",
        "ADMIN_EMAIL= INITIAL@EXAMPLE.TEST ",
        "ADMIN_PASSWORD=mot-de-passe-initial-test"
})
@Transactional
class InitialisationAdministrateurSecurityTest {

    @Autowired CompteRepository comptes;
    @Autowired PasswordEncoder encoder;
    @Autowired Validator validator;
    @Autowired InitialisationAdministrateur initialisation;
    @Autowired PlatformTransactionManager transactionManager;

    private void executer(String email, String password) {
        MockEnvironment env = new MockEnvironment();
        if (email != null) {
            env.setProperty("ADMIN_EMAIL", email);
        }
        if (password != null) {
            env.setProperty("ADMIN_PASSWORD", password);
        }
        // La transaction de test contient tous les repositories reels de cet appel.
        new InitialisationAdministrateur(comptes, encoder, validator, env).run(new DefaultApplicationArguments());
    }

    @Test
    void demarrageCreeUnSeulAdministrateurHacheEtTransactionnel() {
        assertThat(AopUtils.isAopProxy(initialisation)).isTrue();
        assertThat(comptes.count()).isEqualTo(1);
        Compte compte = comptes.findByEmailIgnoreCase("initial@example.test").orElseThrow();
        assertThat(compte.isActif()).isTrue();
        assertThat(compte.getRole()).isEqualTo(Role.ADMIN);
        assertThat(encoder.matches("mot-de-passe-initial-test", compte.getMotDePasseHash())).isTrue();
        assertThat(compte.getMotDePasseHash()).isNotEqualTo("mot-de-passe-initial-test");
        assertThat(comptes.existsByRole(Role.ADMIN)).isTrue();
        assertThat(comptes.existsByRole(Role.ENSEIGNANT)).isFalse();
    }

    @Test
    void administrateurExistantNeDemandeNiNeRemplaceLesSecrets() {
        Compte compte = comptes.findAll().get(0);
        Long id = compte.getId();
        String hash = compte.getMotDePasseHash();
        compte.setActif(false);
        executer(null, null);
        executer("autre@example.test", "autre-mot-de-passe-test");
        comptes.flush();
        assertThat(comptes.count()).isEqualTo(1);
        Compte conserve = comptes.findById(id).orElseThrow();
        assertThat(conserve.getEmail()).isEqualTo("initial@example.test");
        assertThat(conserve.getMotDePasseHash()).isEqualTo(hash);
        assertThat(conserve.isActif()).isFalse();
    }

    static Stream<Arguments> valeursInvalides() {
        return Stream.of(Arguments.of(null, null), Arguments.of("admin@example.test", null),
                Arguments.of(null, "mot-de-passe-test"), Arguments.of("", "mot-de-passe-test"),
                Arguments.of("invalide", "mot-de-passe-test"), Arguments.of("a".repeat(145) + "@example.test", "mot-de-passe-test"),
                Arguments.of("admin@example.test", ""), Arguments.of("admin@example.test", "        "),
                Arguments.of("admin@example.test", "court"), Arguments.of("admin@example.test", "é".repeat(37)));
    }

    @ParameterizedTest
    @MethodSource("valeursInvalides")
    void configurationInvalideRefuseInitialisationSansComptePartiel(String email, String password) {
        comptes.deleteAll();
        comptes.flush();
        assertThatThrownBy(() -> executer(email, password)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Initialisation administrateur impossible")
                .hasNoCause();
        assertThat(comptes.count()).isZero();
    }

    @Test
    void emailDeProfilExistantNeDevientJamaisAdministrateur() {
        comptes.deleteAll();
        Compte profil = new Compte();
        profil.setEmail("etudiant@example.test");
        profil.setRole(Role.ETUDIANT);
        profil.setActif(true);
        profil.setMotDePasseHash(encoder.encode("mot-de-passe-profil-test"));
        comptes.saveAndFlush(profil);
        String hash = profil.getMotDePasseHash();
        assertThatThrownBy(() -> executer(" ETUDIANT@EXAMPLE.TEST ", "mot-de-passe-admin-test"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(comptes.count()).isEqualTo(1);
        assertThat(comptes.findById(profil.getId()).orElseThrow().getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(comptes.findById(profil.getId()).orElseThrow().getMotDePasseHash()).isEqualTo(hash);
        assertThat(comptes.existsByRole(Role.ADMIN)).isFalse();
    }

    @Test
    void borneUtf8EtEspacesDuMotDePasseSontConserves() {
        comptes.deleteAll();
        comptes.flush();
        executer(" ADMIN@EXAMPLE.TEST ", "é".repeat(36));
        Compte compte = comptes.findByEmailIgnoreCase("admin@example.test").orElseThrow();
        assertThat(encoder.matches("é".repeat(36), compte.getMotDePasseHash())).isTrue();
        comptes.deleteAll();
        comptes.flush();
        executer("admin@example.test", " mot-de-passe ");
        assertThat(encoder.matches(" mot-de-passe ", comptes.findAll().get(0).getMotDePasseHash())).isTrue();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollbackAnnuleInitialisationAvecLeVraiProxySpring() {
        Compte avant = comptes.findAll().get(0);
        assertThatThrownBy(() -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            comptes.deleteAll();
            comptes.flush();
            initialisation.run(new DefaultApplicationArguments());
            assertThat(comptes.count()).isEqualTo(1);
            throw new IllegalStateException("Annulation volontaire du test.");
        })).isInstanceOf(IllegalStateException.class).hasMessage("Annulation volontaire du test.");
        assertThat(comptes.findAll()).extracting(Compte::getId).containsExactly(avant.getId());
        assertThat(comptes.findById(avant.getId()).orElseThrow().getMotDePasseHash()).isEqualTo(avant.getMotDePasseHash());
    }
}
