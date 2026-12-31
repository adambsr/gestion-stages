package tn.iit.gestionstages.metier.impl;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tn.iit.gestionstages.support.MariaDbTestSupport;

@ActiveProfiles({"test", "mariadb-test"})
@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_TESTS", matches = "true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MariaDbMapperTest extends MetierMapperTest {

    @DynamicPropertySource
    static void mariaDb(DynamicPropertyRegistry registry) {
        MariaDbTestSupport.configurer(registry);
    }
}
