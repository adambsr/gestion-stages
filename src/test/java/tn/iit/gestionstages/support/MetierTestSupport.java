package tn.iit.gestionstages.support;

import java.time.LocalDate;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.model.Compte;
import tn.iit.gestionstages.repository.*;
import tn.iit.gestionstages.security.ComptePrincipal;

/** Fixtures des tests isoles H2 et MariaDB, sans transaction englobant les appels de service. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:metier;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000",
        "spring.datasource.hikari.maximum-pool-size=8"
})
public abstract class MetierTestSupport {

    protected static final String MOT_DE_PASSE = "Mot-de-passe-test";
    protected static final LocalDate DEBUT = LocalDate.of(2027, 2, 1);
    protected static final LocalDate FIN = LocalDate.of(2027, 5, 31);

    @Autowired protected StageMetierI metier;
    @Autowired protected CompteRepository comptes;
    @Autowired protected EtudiantRepository etudiants;
    @Autowired protected EnseignantRepository enseignants;
    @Autowired protected EntrepriseRepository entreprises;
    @Autowired protected StageRepository stages;
    @Autowired protected EtapeProgressionRepository etapes;
    @Autowired protected DeclarationAvancementRepository declarations;
    @Autowired protected ReunionSuiviRepository reunions;
    @Autowired protected ObservationRepository observations;
    @Autowired protected LivrableRepository livrables;
    @Autowired protected HistoriqueStageRepository historiques;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PlatformTransactionManager transactionManager;
    @Autowired protected DataSource dataSource;

    protected Long adminId;

    @BeforeEach
    void preparerAdministrateur() {
        nettoyer();
        adminId = compteFixture(Role.ADMIN, "admin@example.test");
        connecter(adminId);
    }

    @AfterEach
    void terminer() {
        SecurityContextHolder.clearContext();
        nettoyer();
    }

    protected void nettoyer() {
        // Les variantes MariaDB verifient leur base dediee avant de charger le contexte.
        jdbc.update("update etape_progression set declaration_validee_id = null");
        for (String table : new String[]{"historique_stage", "observation", "reunion_suivi",
                "livrable", "declaration_avancement", "etape_progression", "stage",
                "etudiant", "enseignant", "entreprise", "compte"}) {
            jdbc.update("delete from " + table);
        }
    }

    protected Long compteFixture(Role role, String email) {
        Compte compte = new Compte();
        compte.setEmail(email);
        compte.setRole(role);
        compte.setActif(true);
        compte.setMotDePasseHash(encoder.encode(MOT_DE_PASSE));
        return comptes.saveAndFlush(compte).getId();
    }

    protected void connecter(Long compteId) {
        ComptePrincipal principal = new ComptePrincipal(comptes.findById(compteId).orElseThrow());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        SecurityContextHolder.setContext(context);
    }

    protected EtudiantVue ajouterEtudiant(String suffixe) {
        return metier.ajouterEtudiant(new EtudiantDonnees("IIT-" + suffixe, "Ben Ali", "Amine",
                suffixe + "@example.test", "GL3"), MOT_DE_PASSE);
    }

    protected EnseignantVue ajouterEnseignant(String suffixe) {
        return metier.ajouterEnseignant(new EnseignantDonnees("Mansour", "Leila",
                suffixe + "@example.test", "Informatique"), MOT_DE_PASSE);
    }

    protected EntrepriseVue ajouterEntreprise(String nom) {
        return metier.ajouterEntreprise(new EntrepriseDonnees(nom, null, null, null));
    }

    protected StageDonnees stageDonnees(Long etudiantId, Long entrepriseId) {
        return new StageDonnees(etudiantId, entrepriseId, "Application de suivi", DEBUT, FIN);
    }

    protected Scenario scenario(boolean enCours) {
        connecter(adminId);
        EtudiantVue etudiant = ajouterEtudiant("etudiant");
        EnseignantVue enseignant = ajouterEnseignant("enseignant");
        EntrepriseVue entreprise = ajouterEntreprise("Entreprise test");
        StageVue stage = metier.creerStage(stageDonnees(etudiant.id(), entreprise.id()));
        stage = metier.affecterEncadrant(stage.id(), enseignant.id());
        if (enCours) {
            stage = metier.demarrerStage(stage.id());
        }
        return new Scenario(etudiant, enseignant, entreprise, stage);
    }

    protected Long premiereEtape(Scenario s) {
        connecter(s.etudiant().compteId());
        return metier.listerEtapes(s.stage().id()).get(0).id();
    }

    protected record Scenario(EtudiantVue etudiant, EnseignantVue enseignant,
                              EntrepriseVue entreprise, StageVue stage) {}
}
