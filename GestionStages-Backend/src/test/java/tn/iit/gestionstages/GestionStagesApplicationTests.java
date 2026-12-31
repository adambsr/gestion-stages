package tn.iit.gestionstages;

import java.sql.Connection;
import javax.sql.DataSource;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

import tn.iit.gestionstages.metier.StageMetierI;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class GestionStagesApplicationTests {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private Environment environment;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void contextLoadsWithIsolatedH2AndOneBusinessImplementation() throws Exception {
        assertThat(environment.getActiveProfiles()).containsExactly("test");
        assertThat(environment.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("create-drop");
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("H2");
            assertThat(connection.getMetaData().getURL()).startsWith("jdbc:h2:mem:gestion_stages");
            assertThat(connection.isValid(2)).isTrue();
        }
        assertThat(entityManagerFactory.isOpen()).isTrue();
        assertThat(entityManagerFactory.getMetamodel().getEntities())
                .extracting(type -> type.getName())
                .containsExactlyInAnyOrder("Compte", "Etudiant", "Enseignant", "Entreprise",
                        "Stage", "EtapeProgression", "DeclarationAvancement", "ReunionSuivi",
                        "Observation", "Livrable", "HistoriqueStage", "RevocationCsr");
        assertThat(context.getBeansOfType(org.springframework.data.jpa.repository.JpaRepository.class))
                .hasSize(11);
        assertThat(context.getBeansOfType(StageMetierI.class)).hasSize(1);
        assertThat(org.springframework.aop.support.AopUtils.isAopProxy(context.getBean(StageMetierI.class))).isTrue();
    }
}
