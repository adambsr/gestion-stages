package tn.iit.gestionstages.repository;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import tn.iit.gestionstages.support.MariaDbTestSupport;
import tn.iit.gestionstages.model.*;
import tn.iit.gestionstages.metier.enums.*;

import static org.assertj.core.api.Assertions.assertThat;
import static tn.iit.gestionstages.support.DonneesPersistance.*;

/** Verification native facultative sur une base dediee, jamais la base locale. */
@DataJpaTest(showSql = false)
@ActiveProfiles({"test", "mariadb-test"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_TESTS", matches = "true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MariaDbPersistenceTest {

    @DynamicPropertySource
    static void mariaDb(DynamicPropertyRegistry registry) {
        MariaDbTestSupport.configurer(registry);
    }

    @Autowired TestEntityManager em;
    @Autowired DataSource dataSource;
    @Autowired StageRepository stages;
    @Autowired DeclarationAvancementRepository declarations;

    @Test
    void schemaEtRequetesFonctionnentSurMariaDb() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("MariaDB");
            assertThat(connection.getCatalog()).isEqualTo("gestion_stages_persistence_test");
        }
        Stage s = stage(em, "mariadb");
        EtapeProgression e = etape(em, s, 1);
        DeclarationAvancement d = declaration(em, e, "Réalisation terminée");
        e.setDeclarationValidee(d);
        e.setValidateur(s.getEnseignant());
        e.setDateValidation(DATE);
        e.setEtat(EtatEtape.VALIDEE);
        em.flush();
        em.clear();

        assertThat(stages.findByEtudiantId(s.getEtudiant().getId())).hasSize(1);
        assertThat(declarations.findById(d.getId()).orElseThrow().getDateDeclaration()).isEqualTo(DATE);
        assertThat(stages.chercherPourMiseAJour(s.getId())).isPresent();
    }
}
